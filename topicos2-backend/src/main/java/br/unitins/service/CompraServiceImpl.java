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
    PixPayloadService pixPayloadService;

    @Override
    public CompraResponseDTO criar(Long carroId, String compradorSubject, String compradorEmail) {
        pixPayloadService.verificarConfiguracao();
        Compra compra = persistenceService.reservar(carroId, compradorSubject, compradorEmail);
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
        return CompraAdminResponseDTO.valueOf(persistenceService.confirmar(id, administradorSubject));
    }

    @Override
    public CompraAdminResponseDTO cancelar(Long id, String administradorSubject) {
        return CompraAdminResponseDTO.valueOf(persistenceService.cancelar(id, administradorSubject));
    }

    @Override
    public CompraClienteResponseDTO cancelarPeloCliente(Long id, String compradorSubject) {
        return CompraClienteResponseDTO.valueOf(
                persistenceService.cancelarPeloCliente(id, compradorSubject));
    }
}
