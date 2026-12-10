package br.unitins.dto;

import java.math.BigDecimal;

import br.unitins.model.Estado;

public record EstadoResponseDTO(
    Long id,
    String nome,
    String sigla,
    BigDecimal aliquotaIpva,
    Integer anosIsencaoIpva,
    boolean isentoEletrico,
    BigDecimal taxaLicenciamento
) {

    public static EstadoResponseDTO valueOf(Estado estado) {
        return new EstadoResponseDTO(
            estado.getId(),
            estado.getNome(),
            estado.getSigla(),
            estado.getAliquotaIpva(),
            estado.getAnosIsencaoIpva(),
            estado.isIsentoEletrico(),
            estado.getTaxaLicenciamento()
        );
    }
}
