package br.unitins.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class Opcional extends DefaultEntity {

    @Column(nullable = false, unique = true, length = 120)
    private String nome;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }
}
