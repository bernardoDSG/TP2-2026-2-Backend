package br.unitins.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CompraRequestDTO(@NotNull @Positive Long carroId) {
}
