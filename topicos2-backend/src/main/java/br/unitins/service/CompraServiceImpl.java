package br.unitins.service;

import java.util.List;

import br.unitins.dto.CompraAdminResponseDTO;
import br.unitins.dto.CompraClienteResponseDTO;
import br.unitins.dto.CompraResponseDTO;
import br.unitins.model.Compra;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CompraServiceImpl implements CompraService {

    @Inject
    CompraPersistenceService persistenceService;

    @Inject
    MercadoPagoPaymentService mercadoPagoPaymentService;

    @Override
    public CompraResponseDTO criar(Long carroId, String compradorSubject, String compradorEmail) {
        Long vencida = persistenceService.buscarReservaVencidaDoCarro(carroId, java.time.Instant.now());
        if (vencida != null) {
            mercadoPagoPaymentService.processarExpiracao(vencida);
        }
        Compra compra = persistenceService.reservar(carroId, compradorSubject, compradorEmail);
        compra = mercadoPagoPaymentService.prepararPagamento(compra.getId());
        return CompraResponseDTO.valueOf(compra);
    }

    @Override
    public CompraResponseDTO buscar(Long id, String compradorSubject, boolean administrador) {
        return CompraResponseDTO.valueOf(
                persistenceService.buscarAutorizada(id, compradorSubject, administrador));
    }

    @Override
    @Transactional
    public List<CompraClienteResponseDTO> listarDoComprador(String compradorSubject) {
        return persistenceService.listarDoComprador(compradorSubject).stream()
                .map(CompraClienteResponseDTO::valueOf)
                .toList();
    }

    @Override
    @Transactional
    public List<CompraAdminResponseDTO> listarParaAdministracao() {
        return persistenceService.listarParaAdministracao().stream()
                .map(CompraAdminResponseDTO::valueOf)
                .toList();
    }

    @Override
    public CompraAdminResponseDTO confirmar(Long id, String administradorSubject) {
        return CompraAdminResponseDTO.valueOf(mercadoPagoPaymentService.confirmarPagamento(id));
    }

    @Override
    public CompraAdminResponseDTO cancelar(Long id, String administradorSubject) {
        return CompraAdminResponseDTO.valueOf(
                mercadoPagoPaymentService.cancelarReserva(id, administradorSubject, false));
    }

    @Override
    public CompraClienteResponseDTO cancelarPeloCliente(Long id, String compradorSubject) {
        Compra compra = persistenceService.buscarAutorizada(id, compradorSubject, false);
        return CompraClienteResponseDTO.valueOf(
                mercadoPagoPaymentService.cancelarReserva(compra.getId(), compradorSubject, true));
    }
}
