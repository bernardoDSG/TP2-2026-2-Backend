package br.unitins.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.unitins.model.Compra;

public record CompraClienteResponseDTO(
        Long id,
        Long carroId,
        String status,
        BigDecimal valor,
        String carroNome,
        Instant criadaEm,
        Instant expiraEm) {

    public static CompraClienteResponseDTO valueOf(Compra compra) {
        return new CompraClienteResponseDTO(
                compra.getId(),
                compra.getCarro().getId(),
                compra.getStatus().name(),
                compra.getValor(),
                compra.getCarro().getMarca().getNome() + " " + compra.getCarro().getNome(),
                compra.getCriadaEm(),
                compra.getExpiraEm());
    }
}
