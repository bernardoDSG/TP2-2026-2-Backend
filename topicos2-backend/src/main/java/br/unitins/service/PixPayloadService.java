package br.unitins.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class PixPayloadService {

    private static final String NOT_CONFIGURED = "__UNCONFIGURED__";

    @ConfigProperty(name = "pix.receiver-key", defaultValue = NOT_CONFIGURED)
    String receiverKey;

    @ConfigProperty(name = "pix.merchant.name", defaultValue = NOT_CONFIGURED)
    String merchantName;

    @ConfigProperty(name = "pix.merchant.city", defaultValue = NOT_CONFIGURED)
    String merchantCity;

    @ConfigProperty(name = "pix.reservation.amount", defaultValue = "500.00")
    String reservationAmount;

    public void verificarConfiguracao() {
        if (naoConfigurado(receiverKey) || naoConfigurado(merchantName) || naoConfigurado(merchantCity)) {
            throw new WebApplicationException(
                    "Pix indisponível: configure PIX_RECEIVER_KEY, PIX_MERCHANT_NAME e PIX_MERCHANT_CITY no backend.",
                    Response.Status.SERVICE_UNAVAILABLE);
        }
    }

    public BigDecimal valorTaxaReserva() {
        try {
            BigDecimal amount = new BigDecimal(reservationAmount.trim()).setScale(2, RoundingMode.UNNECESSARY);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException();
            }
            return amount;
        } catch (RuntimeException exception) {
            throw new WebApplicationException(
                    "PIX_RESERVATION_AMOUNT deve ser um valor positivo com até duas casas decimais.",
                    Response.Status.SERVICE_UNAVAILABLE);
        }
    }

    private boolean naoConfigurado(String value) {
        return value == null || value.isBlank() || NOT_CONFIGURED.equals(value);
    }

    public String gerarCodigo(BigDecimal amount, String txid) {
        verificarConfiguracao();
        String key = receiverKey.trim();
        if (key.getBytes(StandardCharsets.UTF_8).length > 77 || containsControlCharacter(key)) {
            throw configuracaoInvalida("PIX_RECEIVER_KEY deve ser uma chave Pix válida com até 77 bytes.");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("O valor Pix deve ser positivo.");
        }
        if (txid == null || !txid.matches("[A-Za-z0-9]{1,25}")) {
            throw new IllegalArgumentException("O identificador Pix deve ter até 25 caracteres alfanuméricos.");
        }

        String name = normalizarCampo(merchantName, 25, "PIX_MERCHANT_NAME");
        String city = normalizarCampo(merchantCity, 15, "PIX_MERCHANT_CITY");
        String formattedAmount = amount.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
        String accountInfo = tlv("00", "br.gov.bcb.pix") + tlv("01", key);
        String additionalData = tlv("05", txid);
        String payload = tlv("00", "01")
                + tlv("26", accountInfo)
                + tlv("52", "0000")
                + tlv("53", "986")
                + tlv("54", formattedAmount)
                + tlv("58", "BR")
                + tlv("59", name)
                + tlv("60", city)
                + tlv("62", additionalData)
                + "6304";
        return payload + crc16(payload);
    }

    private String normalizarCampo(String value, int maxLength, String variable) {
        String normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9 .-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (normalized.isEmpty() || normalized.length() > maxLength) {
            throw configuracaoInvalida(variable + " deve conter até " + maxLength
                    + " caracteres válidos para o QR Pix.");
        }
        return normalized;
    }

    private String tlv(String id, String value) {
        int length = value.getBytes(StandardCharsets.UTF_8).length;
        if (length > 99) {
            throw new IllegalArgumentException("Campo Pix excede o limite do formato BR Code.");
        }
        return id + String.format(Locale.ROOT, "%02d", length) + value;
    }

    private String crc16(String value) {
        int crc = 0xFFFF;
        for (byte current : value.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (current & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc & 0x8000) != 0
                        ? ((crc << 1) ^ 0x1021) & 0xFFFF
                        : (crc << 1) & 0xFFFF;
            }
        }
        return String.format(Locale.ROOT, "%04X", crc & 0xFFFF);
    }

    private boolean containsControlCharacter(String value) {
        return value.chars().anyMatch(Character::isISOControl);
    }

    private WebApplicationException configuracaoInvalida(String message) {
        return new WebApplicationException(message, Response.Status.SERVICE_UNAVAILABLE);
    }
}
