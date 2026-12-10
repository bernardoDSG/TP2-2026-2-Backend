package br.unitins.dto;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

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
    String statusVenda,
    String versao,
    BigDecimal precoAnterior,
    String cambio,
    String cambioLabel,
    String combustivel,
    String combustivelLabel,
    Integer anoFabricacao,
    Integer anoModelo,
    Integer quilometragem,
    Integer portas,
    BigDecimal consumoMedioKmL,
    String garantia,
    String descricao,
    List<OpcionalResponseDTO> opcionais
) {

    public static CarroResponseDTO valueOf(Carro carro) {
        List<OpcionalResponseDTO> opcionais = carro.getOpcionais() == null
                ? List.of()
                : carro.getOpcionais().stream()
                        .sorted(Comparator.comparing(o -> o.getNome() == null ? "" : o.getNome().toLowerCase()))
                        .map(OpcionalResponseDTO::valueOf)
                        .toList();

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
                carro.getStatusVenda().name(),
                carro.getVersao(),
                carro.getPrecoAnterior(),
                carro.getCambio() == null ? null : carro.getCambio().name(),
                carro.getCambio() == null ? null : carro.getCambio().getLabel(),
                carro.getCombustivel() == null ? null : carro.getCombustivel().name(),
                carro.getCombustivel() == null ? null : carro.getCombustivel().getLabel(),
                carro.getAnoFabricacao(),
                carro.getAnoModelo(),
                carro.getQuilometragem(),
                carro.getPortas(),
                carro.getConsumoMedioKmL(),
                carro.getGarantia(),
                carro.getDescricao(),
                opcionais);
    }
}
