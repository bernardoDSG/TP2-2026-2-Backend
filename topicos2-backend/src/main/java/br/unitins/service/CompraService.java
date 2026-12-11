package br.unitins.service;
import java.util.List;

import br.unitins.dto.CompraAdminResponseDTO;
import br.unitins.dto.CompraClienteResponseDTO;
import br.unitins.dto.CompraResponseDTO;

public interface CompraService {
    CompraResponseDTO criar(Long carroId, String compradorSubject, String compradorEmail);
    CompraResponseDTO buscar(Long id, String compradorSubject, boolean administrador);
    List<CompraClienteResponseDTO> listarDoComprador(String compradorSubject);
    List<CompraAdminResponseDTO> listarParaAdministracao();
    CompraAdminResponseDTO confirmar(Long id, String administradorSubject);
    CompraAdminResponseDTO cancelar(Long id, String administradorSubject);
    CompraClienteResponseDTO cancelarPeloCliente(Long id, String compradorSubject);
}
