package br.unitins.model;

public enum TipoCambio {
    MANUAL("Manual"),
    AUTOMATICO("Automático"),
    CVT("CVT"),
    AUTOMATIZADO("Automatizado");

    private final String label;

    TipoCambio(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
