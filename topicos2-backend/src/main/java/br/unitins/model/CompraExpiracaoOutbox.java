package br.unitins.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "compra_expiracao_outbox")
public class CompraExpiracaoOutbox extends DefaultEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "compra_id", nullable = false, unique = true)
    private Compra compra;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm = Instant.now();

    @Column(name = "proxima_tentativa_em", nullable = false)
    private Instant proximaTentativaEm = Instant.now();

    @Column(name = "publicada_em")
    private Instant publicadaEm;

    @Column(name = "tentativas", nullable = false)
    private int tentativas;

    public Compra getCompra() { return compra; }
    public void setCompra(Compra compra) { this.compra = compra; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getProximaTentativaEm() { return proximaTentativaEm; }
    public void setProximaTentativaEm(Instant proximaTentativaEm) {
        this.proximaTentativaEm = proximaTentativaEm;
    }
    public Instant getPublicadaEm() { return publicadaEm; }
    public void setPublicadaEm(Instant publicadaEm) { this.publicadaEm = publicadaEm; }
    public int getTentativas() { return tentativas; }
    public void incrementarTentativas() { tentativas++; }
}
