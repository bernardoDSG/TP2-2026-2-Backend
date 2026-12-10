package br.unitins.dto;

import java.math.BigDecimal;
import java.util.List;

import br.unitins.model.TipoCambio;
import br.unitins.model.TipoCombustivel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CarroRequestDTO(
    String nome,
    Long StatusUsoId,
    Long corId,
    Long marcaId,
    Long categoriaId,
    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal preco,
    @Size(max = 160) String versao,
    @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal precoAnterior,
    TipoCambio cambio,
    TipoCombustivel combustivel,
    @Min(1950) @Max(2100) Integer anoFabricacao,
    @Min(1950) @Max(2100) Integer anoModelo,
    @Min(0) @Max(2000000) Integer quilometragem,
    @Min(2) @Max(6) Integer portas,
    @DecimalMin("1.00") @Digits(integer = 3, fraction = 2) BigDecimal consumoMedioKmL,
    @Size(max = 160) String garantia,
    @Size(max = 4000) String descricao,
    List<Long> opcionaisIds
) {
}
