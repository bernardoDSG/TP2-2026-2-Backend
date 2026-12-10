package br.unitins.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class Estado extends DefaultEntity {

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, unique = true, length = 2)
    private String sigla;

    @Column(name = "aliquota_ipva", nullable = false, precision = 5, scale = 2)
    private BigDecimal aliquotaIpva = new BigDecimal("3.00");

    @Column(name = "anos_isencao_ipva", nullable = false)
    private Integer anosIsencaoIpva = 15;

    @Column(name = "isento_eletrico", nullable = false)
    private boolean isentoEletrico = false;

    @Column(name = "taxa_licenciamento", nullable = false, precision = 10, scale = 2)
    private BigDecimal taxaLicenciamento = new BigDecimal("150.00");

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getSigla() {
        return sigla;
    }

    public void setSigla(String sigla) {
        this.sigla = sigla;
    }

    public BigDecimal getAliquotaIpva() {
        return aliquotaIpva;
    }

    public void setAliquotaIpva(BigDecimal aliquotaIpva) {
        this.aliquotaIpva = aliquotaIpva;
    }

    public Integer getAnosIsencaoIpva() {
        return anosIsencaoIpva;
    }

    public void setAnosIsencaoIpva(Integer anosIsencaoIpva) {
        this.anosIsencaoIpva = anosIsencaoIpva;
    }

    public boolean isIsentoEletrico() {
        return isentoEletrico;
    }

    public void setIsentoEletrico(boolean isentoEletrico) {
        this.isentoEletrico = isentoEletrico;
    }

    public BigDecimal getTaxaLicenciamento() {
        return taxaLicenciamento;
    }

    public void setTaxaLicenciamento(BigDecimal taxaLicenciamento) {
        this.taxaLicenciamento = taxaLicenciamento;
    }
}
