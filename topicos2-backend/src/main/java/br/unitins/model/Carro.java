package br.unitins.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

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
}
