package br.unitins.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.unitins.model.Compra;

public record CompraResponseDTO(
        Long id,
        String status,
        BigDecimal valor,
        String carroNome,
        String pixTxid,
        String pixCopiaECola,
        Instant criadaEm,
        Instant expiraEm) {

    public static CompraResponseDTO valueOf(Compra compra) {
        return new CompraResponseDTO(
                compra.getId(),
                compra.getStatus().name(),
                compra.getValor(),
                compra.getCarro().getMarca().getNome() + " " + compra.getCarro().getNome(),
                compra.getPixTxid(),
                compra.getStatus() == br.unitins.model.StatusCompra.AGUARDANDO_PAGAMENTO
                        ? compra.getPixCopiaECola()
                        : null,
                compra.getCriadaEm(),
                compra.getExpiraEm());
    }
}
