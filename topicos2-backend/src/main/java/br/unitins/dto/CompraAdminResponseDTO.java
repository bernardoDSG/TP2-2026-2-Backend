package br.unitins.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.unitins.model.Compra;

public record CompraAdminResponseDTO(
        Long id,
        String status,
        BigDecimal valor,
        String carroNome,
        String compradorEmail,
        String pixTxid,
        Instant criadaEm,
        Instant expiraEm) {

    public static CompraAdminResponseDTO valueOf(Compra compra) {
        return new CompraAdminResponseDTO(
                compra.getId(),
                compra.getStatus().name(),
                compra.getValor(),
                compra.getCarro().getMarca().getNome() + " " + compra.getCarro().getNome(),
                compra.getCompradorEmail(),
                compra.getPixTxid(),
                compra.getCriadaEm(),
                compra.getExpiraEm());
    }
}
