package br.unitins.dto;

import java.math.BigDecimal;

import br.unitins.model.Carro;

public record CarroResponseDTO(
    Long id,
    String codigoVeiculo,
    String nome,
    String statusUso,
    String nomeCarro,
    Long statusUsoId,
    Long marcaId,
    String marcaNome,
    Long categoriaId,
    String categoriaNome,
    Long corId,
    String corNome,
    String tonalidade,
    String imagemUrl,
    BigDecimal preco,
    String statusVenda
) {

    public static CarroResponseDTO valueOf(Carro carro) {
        return new CarroResponseDTO(
                carro.getId(),
                carro.getCodigoVeiculo(),
                carro.getMarca().getNome() + " " + carro.getNome(),
                carro.getStatusUso() == null ? null : carro.getStatusUso().name(),
                carro.getNome(),
                carro.getStatusUso() == null ? null : carro.getStatusUso().getId(),
                carro.getMarca().getId(),
                carro.getMarca().getNome(),
                carro.getCategoria().getId(),
                carro.getCategoria().getNome(),
                carro.getCor().getId(),
                carro.getCor().getNome(),
                carro.getCor().getTonalidade().getNOME(),
                carro.isPossuiImagem() ? "/carros/" + carro.getId() + "/imagem" : null,
                carro.getPreco(),
                carro.getStatusVenda().name());
    }
}
