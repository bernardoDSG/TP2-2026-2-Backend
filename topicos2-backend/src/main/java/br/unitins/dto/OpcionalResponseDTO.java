package br.unitins.dto;

import br.unitins.model.Opcional;

public record OpcionalResponseDTO(Long id, String nome) {

    public static OpcionalResponseDTO valueOf(Opcional opcional) {
        return new OpcionalResponseDTO(opcional.getId(), opcional.getNome());
    }
}
