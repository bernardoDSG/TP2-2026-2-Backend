package br.unitins.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
import org.eclipse.microprofile.config.inject.ConfigProperty;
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

    @ConfigProperty(name = "pix.reservation.amount", defaultValue = "500.00")
    String reservationAmount;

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
                throw new WebApplicationException(
                        "A reserva venceu e o Mercado Pago está cancelando o pagamento.",
                        Response.Status.CONFLICT);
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
        BigDecimal valorReserva = valorTaxaReserva();
        compra.setPixTxid(txid);
        compra.setCompradorSubject(compradorSubject);
        compra.setCompradorEmail(compradorEmail);
        compra.setCarro(carro);
        compra.setValor(valorReserva);
        compra.setStatus(StatusCompra.AGUARDANDO_PAGAMENTO);
        Instant criadaEm = Instant.now();
        compra.setCriadaEm(criadaEm);
        compra.setExpiraEm(criadaEm.plus(DURACAO_RESERVA));
        carro.setStatusVenda(StatusVenda.RESERVADO);
        compraRepository.persist(compra);
        compraRepository.flush();
        CompraExpiracaoOutbox evento = new CompraExpiracaoOutbox();
        evento.setCompra(compra);
        expiracaoOutboxRepository.persist(evento);
        return compra;
    }

    private BigDecimal valorTaxaReserva() {
        try {
            BigDecimal amount = new BigDecimal(reservationAmount.trim())
                    .setScale(2, RoundingMode.UNNECESSARY);
            if (amount.signum() <= 0) throw new NumberFormatException();
            return amount;
        } catch (RuntimeException exception) {
            throw new WebApplicationException(
                    "PIX_RESERVATION_AMOUNT deve ser um valor positivo com até duas casas decimais.",
                    Response.Status.SERVICE_UNAVAILABLE);
        }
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
    public Long buscarReservaVencidaDoCarro(Long carroId, Instant agora) {
        Compra compra = compraRepository.find(
                        "carro.id = ?1 and status = ?2 and expiraEm is not null and expiraEm <= ?3 "
                                + "order by expiraEm",
                        carroId, StatusCompra.AGUARDANDO_PAGAMENTO, agora)
                .firstResult();
        return compra == null ? null : compra.getId();
    }

    @Transactional
    public CompraPagamento buscarParaPagamento(Long compraId) {
        Compra compra = compraRepository.findByIdOptional(compraId).orElse(null);
        if (compra == null) return null;
        return CompraPagamento.valueOf(compra);
    }

    @Transactional
    public Compra registrarPagamentoMercadoPago(
            Long compraId,
            String paymentId,
            String paymentStatus,
            String qrCode) {
        Compra compra = compraRepository.findByIdOptional(compraId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Compra não encontrada."));
        if (compra.getMercadoPagoPaymentId() != null
                && !compra.getMercadoPagoPaymentId().equals(paymentId)) {
            throw new WebApplicationException("A compra já está vinculada a outro pagamento.",
                    Response.Status.CONFLICT);
        }
        compra.setMercadoPagoPaymentId(paymentId);
        compra.setMercadoPagoStatus(paymentStatus);
        if (qrCode != null && !qrCode.isBlank()
                && compra.getStatus() == StatusCompra.AGUARDANDO_PAGAMENTO) {
            compra.setPixCopiaECola(qrCode);
        }
        return compra;
    }

    @Transactional
    public Compra confirmarPagamentoMercadoPago(Long compraId, String paymentId, Instant aprovadoEm) {
        Compra compra = compraRepository.findByIdOptional(compraId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Compra não encontrada."));
        if (compra.getMercadoPagoPaymentId() != null
                && !compra.getMercadoPagoPaymentId().equals(paymentId)) {
            throw new WebApplicationException("O pagamento não corresponde à compra.",
                    Response.Status.CONFLICT);
        }
        compra.setMercadoPagoPaymentId(paymentId);
        compra.setMercadoPagoStatus("approved");
        compra.setMercadoPagoAprovadoEm(aprovadoEm);
        if (compra.getStatus() == StatusCompra.PAGA) return compra;
        if (compra.getStatus() != StatusCompra.AGUARDANDO_PAGAMENTO) {
            throw new WebApplicationException(
                    "O pagamento foi aprovado após a reserva ser encerrada; é necessária reconciliação administrativa.",
                    Response.Status.CONFLICT);
        }
        Carro carro = buscarCarroBloqueado(compra);
        if (carro.getStatusVenda() != StatusVenda.RESERVADO) {
            throw new WebApplicationException("O veículo não está mais reservado para esta compra.",
                    Response.Status.CONFLICT);
        }
        compra.setStatus(StatusCompra.PAGA);
        compra.setRevisadaPor("MERCADO_PAGO");
        compra.setRevisadaEm(aprovadoEm == null ? Instant.now() : aprovadoEm);
        carro.setStatusVenda(StatusVenda.VENDIDO);
        return compra;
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

    @Transactional
    public Compra buscarPorMercadoPagoPaymentId(String paymentId) {
        return compraRepository.find("mercadoPagoPaymentId", paymentId).firstResult();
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

    public record CompraPagamento(
            Long id,
            BigDecimal valor,
            String compradorEmail,
            String pixTxid,
            String mercadoPagoPaymentId,
            String mercadoPagoStatus,
            String pixCopiaECola,
            Instant criadaEm,
            Instant expiraEm,
            StatusCompra status) {

        private static CompraPagamento valueOf(Compra compra) {
            return new CompraPagamento(
                    compra.getId(),
                    compra.getValor(),
                    compra.getCompradorEmail(),
                    compra.getPixTxid(),
                    compra.getMercadoPagoPaymentId(),
                    compra.getMercadoPagoStatus(),
                    compra.getPixCopiaECola(),
                    compra.getCriadaEm(),
                    compra.getExpiraEm(),
                    compra.getStatus());
        }
    }
}
