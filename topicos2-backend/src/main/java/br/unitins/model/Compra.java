package br.unitins.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_compra_pix_txid", columnNames = "pix_txid"))
public class Compra extends DefaultEntity {

    @Column(name = "comprador_subject", nullable = false, length = 100)
    private String compradorSubject;

    @Column(name = "comprador_email", nullable = false, length = 160)
    private String compradorEmail;

    @ManyToOne(optional = false)
    @JoinColumn(name = "carro_id", nullable = false)
    private Carro carro;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusCompra status = StatusCompra.AGUARDANDO_PAGAMENTO;

    @Column(name = "pix_txid", nullable = false, length = 25)
    private String pixTxid;

    @Column(name = "pix_copia_e_cola", columnDefinition = "text")
    private String pixCopiaECola;

    @Column(name = "mercado_pago_payment_id", length = 64, unique = true)
    private String mercadoPagoPaymentId;

    @Column(name = "mercado_pago_status", length = 30)
    private String mercadoPagoStatus;

    @Column(name = "mercado_pago_aprovado_em")
    private Instant mercadoPagoAprovadoEm;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm = Instant.now();

    @Column(name = "expira_em")
    private Instant expiraEm;

    @Column(name = "revisada_em")
    private Instant revisadaEm;

    @Column(name = "revisada_por", length = 100)
    private String revisadaPor;

    public String getCompradorSubject() { return compradorSubject; }
    public void setCompradorSubject(String compradorSubject) { this.compradorSubject = compradorSubject; }
    public String getCompradorEmail() { return compradorEmail; }
    public void setCompradorEmail(String compradorEmail) { this.compradorEmail = compradorEmail; }
    public Carro getCarro() { return carro; }
    public void setCarro(Carro carro) { this.carro = carro; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public StatusCompra getStatus() { return status; }
    public void setStatus(StatusCompra status) { this.status = status; }
    public String getPixTxid() { return pixTxid; }
    public void setPixTxid(String pixTxid) { this.pixTxid = pixTxid; }
    public String getPixCopiaECola() { return pixCopiaECola; }
    public void setPixCopiaECola(String pixCopiaECola) { this.pixCopiaECola = pixCopiaECola; }
    public String getMercadoPagoPaymentId() { return mercadoPagoPaymentId; }
    public void setMercadoPagoPaymentId(String mercadoPagoPaymentId) { this.mercadoPagoPaymentId = mercadoPagoPaymentId; }
    public String getMercadoPagoStatus() { return mercadoPagoStatus; }
    public void setMercadoPagoStatus(String mercadoPagoStatus) { this.mercadoPagoStatus = mercadoPagoStatus; }
    public Instant getMercadoPagoAprovadoEm() { return mercadoPagoAprovadoEm; }
    public void setMercadoPagoAprovadoEm(Instant mercadoPagoAprovadoEm) { this.mercadoPagoAprovadoEm = mercadoPagoAprovadoEm; }
    public Instant getCriadaEm() { return criadaEm; }
    public void setCriadaEm(Instant criadaEm) { this.criadaEm = criadaEm; }
    public Instant getExpiraEm() { return expiraEm; }
    public void setExpiraEm(Instant expiraEm) { this.expiraEm = expiraEm; }
    public Instant getRevisadaEm() { return revisadaEm; }
    public void setRevisadaEm(Instant revisadaEm) { this.revisadaEm = revisadaEm; }
    public String getRevisadaPor() { return revisadaPor; }
    public void setRevisadaPor(String revisadaPor) { this.revisadaPor = revisadaPor; }
}
