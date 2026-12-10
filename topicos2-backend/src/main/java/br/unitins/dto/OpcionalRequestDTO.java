package br.unitins.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OpcionalRequestDTO(
    @NotBlank @Size(max = 120) String nome
) {}
