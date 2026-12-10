package br.unitins.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EstadoRequestDTO(
    @NotBlank @Size(max = 100) String nome,
    @NotBlank @Pattern(regexp = "[A-Za-z]{2}") String sigla,
    @DecimalMin("0.00") @DecimalMax("10.00") @Digits(integer = 3, fraction = 2) BigDecimal aliquotaIpva,
    @Min(0) @Max(50) Integer anosIsencaoIpva,
    Boolean isentoEletrico,
    @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal taxaLicenciamento
) {}
