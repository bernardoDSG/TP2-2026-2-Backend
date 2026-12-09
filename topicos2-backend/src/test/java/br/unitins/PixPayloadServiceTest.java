package br.unitins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import br.unitins.service.PixPayloadService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class PixPayloadServiceTest {

    @Inject
    PixPayloadService pixPayloadService;

    @Test
    void createsStaticPixPayloadWithAmountTxidAndValidCrc() {
        String payload = pixPayloadService.gerarCodigo(
                new BigDecimal("1.00"),
                "TP2ABCDEFGHIJKLMNOPQRSTUV");

        assertEquals(
                "00020126360014br.gov.bcb.pix01140000000000000052040000530398654041.005802BR"
                        + "5905TESTE6006PALMAS62290525TP2ABCDEFGHIJKLMNOPQRSTUV6304CE7C",
                payload);
    }

    @Test
    void rejectsTxidLongerThanPixLimit() {
        assertThrows(IllegalArgumentException.class, () -> pixPayloadService.gerarCodigo(
                new BigDecimal("1.00"),
                "TP2ABCDEFGHIJKLMNOPQRSTUVW"));
    }
}
