package br.unitins.model;

import java.math.BigDecimal;

public enum TipoCombustivel {
    FLEX("Flex", new BigDecimal("6.19")),
    GASOLINA("Gasolina", new BigDecimal("6.29")),
    ETANOL("Etanol", new BigDecimal("4.39")),
    DIESEL("Diesel", new BigDecimal("6.09")),
    HIBRIDO("Híbrido", new BigDecimal("6.19")),
    ELETRICO("Elétrico", new BigDecimal("0.95"));

    private final String label;
    private final BigDecimal precoMedioReferencia;

    TipoCombustivel(String label, BigDecimal precoMedioReferencia) {
        this.label = label;
        this.precoMedioReferencia = precoMedioReferencia;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getPrecoMedioReferencia() {
        return precoMedioReferencia;
    }
}
