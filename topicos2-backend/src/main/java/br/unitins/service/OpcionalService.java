package br.unitins.service;

import java.util.List;

import br.unitins.dto.OpcionalRequestDTO;
import br.unitins.model.Opcional;

public interface OpcionalService {
    List<Opcional> findAll();
    Opcional findById(Long id);
    Opcional create(OpcionalRequestDTO dto);
    Opcional update(Long id, OpcionalRequestDTO dto);
    void delete(Long id);
}
