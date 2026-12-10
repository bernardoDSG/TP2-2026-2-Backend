package br.unitins.model;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;

@Entity 
public class Carro extends DefaultEntity{
    @Column(name = "codigo_veiculo", nullable = false, unique = true, updatable = false, length = 20)
    private String codigoVeiculo;

    private String nome;

    @Column(name = "status_uso")
    private StatusUso statusUso;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_venda", nullable = false, length = 20)
    private StatusVenda statusVenda = StatusVenda.DISPONIVEL;

    @Column(name = "possui_imagem", nullable = false, columnDefinition = "boolean default false")
    private boolean possuiImagem;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cor_id", nullable = false)
    private Cor cor;

    @ManyToOne(optional = false)
    @JoinColumn(name = "marca_id", nullable = false)
    private Marca marca;

    @ManyToOne(optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(length = 160)
    private String versao;

    @Column(name = "preco_anterior", precision = 12, scale = 2)
    private BigDecimal precoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private TipoCambio cambio;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private TipoCombustivel combustivel;

    @Column(name = "ano_fabricacao")
    private Integer anoFabricacao;

    @Column(name = "ano_modelo")
    private Integer anoModelo;

    private Integer quilometragem;

    private Integer portas;

    @Column(name = "consumo_medio_kml", precision = 5, scale = 2)
    private BigDecimal consumoMedioKmL;

    @Column(length = 160)
    private String garantia;

    @Column(columnDefinition = "text")
    private String descricao;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "carro_opcional",
        joinColumns = @JoinColumn(name = "carro_id"),
        inverseJoinColumns = @JoinColumn(name = "opcional_id")
    )
    @OrderBy("nome ASC")
    private Set<Opcional> opcionais = new LinkedHashSet<>();

    public String getCodigoVeiculo() {
        return codigoVeiculo;
    }

    public void setCodigoVeiculo(String codigoVeiculo) {
        this.codigoVeiculo = codigoVeiculo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public StatusUso getStatusUso() {
        return statusUso;
    }

    public void setStatusUso(StatusUso statusUso) {
        this.statusUso = statusUso;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public StatusVenda getStatusVenda() {
        return statusVenda;
    }

    public void setStatusVenda(StatusVenda statusVenda) {
        this.statusVenda = statusVenda;
    }

    public boolean isPossuiImagem() {
        return possuiImagem;
    }

    public void setPossuiImagem(boolean possuiImagem) {
        this.possuiImagem = possuiImagem;
    }

    public Cor getCor() {
        return cor;
    }

    public void setCor(Cor cor) {
        this.cor = cor;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public String getVersao() {
        return versao;
    }

    public void setVersao(String versao) {
        this.versao = versao;
    }

    public BigDecimal getPrecoAnterior() {
        return precoAnterior;
    }

    public void setPrecoAnterior(BigDecimal precoAnterior) {
        this.precoAnterior = precoAnterior;
    }

    public TipoCambio getCambio() {
        return cambio;
    }

    public void setCambio(TipoCambio cambio) {
        this.cambio = cambio;
    }

    public TipoCombustivel getCombustivel() {
        return combustivel;
    }

    public void setCombustivel(TipoCombustivel combustivel) {
        this.combustivel = combustivel;
    }

    public Integer getAnoFabricacao() {
        return anoFabricacao;
    }

    public void setAnoFabricacao(Integer anoFabricacao) {
        this.anoFabricacao = anoFabricacao;
    }

    public Integer getAnoModelo() {
        return anoModelo;
    }

    public void setAnoModelo(Integer anoModelo) {
        this.anoModelo = anoModelo;
    }

    public Integer getQuilometragem() {
        return quilometragem;
    }

    public void setQuilometragem(Integer quilometragem) {
        this.quilometragem = quilometragem;
    }

    public Integer getPortas() {
        return portas;
    }

    public void setPortas(Integer portas) {
        this.portas = portas;
    }

    public BigDecimal getConsumoMedioKmL() {
        return consumoMedioKmL;
    }

    public void setConsumoMedioKmL(BigDecimal consumoMedioKmL) {
        this.consumoMedioKmL = consumoMedioKmL;
    }

    public String getGarantia() {
        return garantia;
    }

    public void setGarantia(String garantia) {
        this.garantia = garantia;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public Set<Opcional> getOpcionais() {
        return opcionais;
    }

    public void setOpcionais(Set<Opcional> opcionais) {
        this.opcionais = opcionais;
    }
}
