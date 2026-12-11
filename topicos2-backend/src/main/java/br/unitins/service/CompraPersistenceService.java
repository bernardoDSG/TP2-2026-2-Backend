package br.unitins.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.unitins.model.Carro;
import br.unitins.model.Compra;
import br.unitins.model.CompraExpiracaoOutbox;
import br.unitins.model.StatusCompra;
import br.unitins.model.StatusVenda;
import br.unitins.repository.CarroRepository;
import br.unitins.repository.CompraExpiracaoOutboxRepository;
import br.unitins.repository.CompraRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class CompraPersistenceService {

    private static final Duration DURACAO_RESERVA = Duration.ofMinutes(2);

    @Inject
    CompraRepository compraRepository;

    @Inject
    CompraExpiracaoOutboxRepository expiracaoOutboxRepository;

    @Inject
    CarroRepository carroRepository;

    @Inject
    PixPayloadService pixPayloadService;

    @Transactional
    public Compra reservar(Long carroId, String compradorSubject, String compradorEmail) {
        Carro carro = carroRepository.findByIdOptional(carroId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Carro não encontrado."));

        Compra compraPaga = compraRepository.find(
                "carro.id = ?1 and compradorSubject = ?2 and status = ?3 order by criadaEm desc",
                carroId, compradorSubject, StatusCompra.PAGA).firstResult();
        if (compraPaga != null) return compraPaga;

        Compra pendente = compraRepository.find(
                "carro.id = ?1 and status = ?2 order by criadaEm desc",
                carroId, StatusCompra.AGUARDANDO_PAGAMENTO).firstResult();
        if (pendente != null) {
            Instant agora = Instant.now();
            if (pendente.getExpiraEm() != null && !pendente.getExpiraEm().isAfter(agora)) {
                expirarReserva(pendente, carro, agora);
                pendente = null;
            }
        }
        if (pendente != null) {
            if (!pendente.getCompradorSubject().equals(compradorSubject)) {
                throw new WebApplicationException("Este carro já está reservado para pagamento.",
                        Response.Status.CONFLICT);
            }
            return pendente;
        }

        if (carro.getStatusVenda() != StatusVenda.DISPONIVEL) {
            throw new WebApplicationException("Este carro não está disponível para compra.",
                    Response.Status.CONFLICT);
        }
        Compra compra = new Compra();
        String txid = "TP2" + UUID.randomUUID().toString().replace("-", "").substring(0, 22)
                .toUpperCase(java.util.Locale.ROOT);
        BigDecimal valorReserva = pixPayloadService.valorTaxaReserva();
        compra.setPixTxid(txid);
        compra.setCompradorSubject(compradorSubject);
        compra.setCompradorEmail(compradorEmail);
        compra.setCarro(carro);
        compra.setValor(valorReserva);
        compra.setStatus(StatusCompra.AGUARDANDO_PAGAMENTO);
        Instant criadaEm = Instant.now();
        compra.setCriadaEm(criadaEm);
        compra.setExpiraEm(criadaEm.plus(DURACAO_RESERVA));
        compra.setPixCopiaECola(pixPayloadService.gerarCodigo(valorReserva, txid));
        carro.setStatusVenda(StatusVenda.RESERVADO);
        compraRepository.persist(compra);
        compraRepository.flush();
        CompraExpiracaoOutbox evento = new CompraExpiracaoOutbox();
        evento.setCompra(compra);
        expiracaoOutboxRepository.persist(evento);
        return compra;
    }

    @Transactional
    public boolean expirar(Long compraId) {
        Compra compra = compraRepository.findByIdOptional(compraId, LockModeType.PESSIMISTIC_WRITE)
                .orElse(null);
        if (compra == null || compra.getStatus() != StatusCompra.AGUARDANDO_PAGAMENTO
                || compra.getExpiraEm() == null || compra.getExpiraEm().isAfter(Instant.now())) {
            return false;
        }

        Carro carro = buscarCarroBloqueado(compra);
        expirarReserva(compra, carro, Instant.now());
        return true;
    }

    @Transactional
    public List<Long> listarReservasVencidas(Instant agora) {
        return compraRepository.find(
                        "status = ?1 and expiraEm is not null and expiraEm <= ?2 order by expiraEm",
                        StatusCompra.AGUARDANDO_PAGAMENTO, agora)
                .page(0, 100)
                .list()
                .stream()
                .map(Compra::getId)
                .toList();
    }

    @Transactional
    public Compra buscarAutorizada(Long id, String compradorSubject, boolean administrador) {
        Compra compra = compraRepository.findByIdOptional(id)
                .orElseThrow(() -> new NotFoundException("Compra não encontrada."));
        if (!administrador && !compra.getCompradorSubject().equals(compradorSubject)) {
            throw new ForbiddenException("Esta compra pertence a outro usuário.");
        }
        return compra;
    }

    @Transactional
    public java.util.List<Compra> listarDoComprador(String compradorSubject) {
        return compraRepository.list(
                "compradorSubject = ?1 order by criadaEm desc",
                compradorSubject);
    }

    @Transactional
    public java.util.List<Compra> listarParaAdministracao() {
        return compraRepository.list(
                "status = ?1 or status = ?2 order by criadaEm asc",
                StatusCompra.AGUARDANDO_PAGAMENTO,
                StatusCompra.PAGA);
    }

    @Transactional
    public Compra confirmar(Long compraId, String administradorSubject) {
        Compra compra = compraRepository.findByIdOptional(compraId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Compra não encontrada."));
        if (compra.getStatus() == StatusCompra.PAGA) return compra;
        if (compra.getStatus() != StatusCompra.AGUARDANDO_PAGAMENTO) {
            throw new WebApplicationException("Esta compra não está aguardando confirmação.",
                    Response.Status.CONFLICT);
        }

        Carro carro = buscarCarroBloqueado(compra);
        if (carro.getStatusVenda() != StatusVenda.RESERVADO) {
            throw new WebApplicationException("O veículo não está mais reservado para esta compra.",
                    Response.Status.CONFLICT);
        }
        compra.setStatus(StatusCompra.PAGA);
        compra.setRevisadaPor(administradorSubject);
        compra.setRevisadaEm(Instant.now());
        carro.setStatusVenda(StatusVenda.VENDIDO);
        return compra;
    }

    @Transactional
    public Compra cancelar(Long compraId, String administradorSubject) {
        Compra compra = compraRepository.findByIdOptional(compraId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Compra não encontrada."));
        if (compra.getStatus() == StatusCompra.CANCELADA) return compra;
        if (compra.getStatus() != StatusCompra.AGUARDANDO_PAGAMENTO) {
            throw new WebApplicationException("Esta compra não pode ser cancelada.",
                    Response.Status.CONFLICT);
        }
        compra.setStatus(StatusCompra.CANCELADA);
        compra.setRevisadaPor(administradorSubject);
        compra.setRevisadaEm(Instant.now());
        Carro carro = buscarCarroBloqueado(compra);
        if (carro.getStatusVenda() == StatusVenda.RESERVADO) {
            carro.setStatusVenda(StatusVenda.DISPONIVEL);
        }
        return compra;
    }

    @Transactional
    public Compra cancelarPeloCliente(Long compraId, String compradorSubject) {
        Compra compra = compraRepository.findByIdOptional(compraId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Reserva não encontrada."));
        if (!compra.getCompradorSubject().equals(compradorSubject)) {
            throw new ForbiddenException("Esta reserva pertence a outro usuário.");
        }
        if (compra.getStatus() == StatusCompra.CANCELADA) return compra;
        if (compra.getStatus() != StatusCompra.AGUARDANDO_PAGAMENTO) {
            throw new WebApplicationException("Esta reserva não pode ser cancelada.",
                    Response.Status.CONFLICT);
        }
        compra.setStatus(StatusCompra.CANCELADA);
        compra.setRevisadaPor(compradorSubject);
        compra.setRevisadaEm(Instant.now());
        Carro carro = buscarCarroBloqueado(compra);
        if (carro.getStatusVenda() == StatusVenda.RESERVADO) {
            carro.setStatusVenda(StatusVenda.DISPONIVEL);
        }
        return compra;
    }

    private Carro buscarCarroBloqueado(Compra compra) {
        return carroRepository.findByIdOptional(compra.getCarro().getId(), LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Carro da compra não encontrado."));
    }

    private void expirarReserva(Compra compra, Carro carro, Instant agora) {
        compra.setStatus(StatusCompra.EXPIRADA);
        compra.setRevisadaPor("SISTEMA");
        compra.setRevisadaEm(agora);
        if (carro.getStatusVenda() == StatusVenda.RESERVADO) {
            carro.setStatusVenda(StatusVenda.DISPONIVEL);
        }
    }
}
