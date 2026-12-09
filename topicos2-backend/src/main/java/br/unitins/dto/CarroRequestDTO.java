package br.unitins.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record CarroRequestDTO(
    String nome,
    Long StatusUsoId,
    Long corId,
    Long marcaId,
    Long categoriaId,
    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal preco
) {
    
}
