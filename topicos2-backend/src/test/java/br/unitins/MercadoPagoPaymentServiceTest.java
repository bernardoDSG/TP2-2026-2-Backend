package br.unitins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.Instant;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.unitins.model.Carro;
import br.unitins.model.Compra;
import br.unitins.model.StatusCompra;
import br.unitins.model.StatusVenda;
import br.unitins.repository.CarroRepository;
import br.unitins.service.CompraPersistenceService;
import br.unitins.service.MercadoPagoApi;
import br.unitins.service.MercadoPagoPaymentService;
import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.TestTransaction;
import jakarta.inject.Inject;

@QuarkusTest
class MercadoPagoPaymentServiceTest {

    @Inject
    CompraPersistenceService persistenceService;

    @Inject
    MercadoPagoPaymentService mercadoPagoPaymentService;

    @Inject
    CarroRepository carroRepository;

    private FakeMercadoPagoApi api;

    @BeforeEach
    void mockMercadoPagoApi() {
        api = new FakeMercadoPagoApi();
        QuarkusMock.installMockForType(api, MercadoPagoApi.class, RestClient.LITERAL);
    }

    @Test
    @TestTransaction
    void createsIdempotentDynamicPixPayment() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra reservada = persistenceService.reservar(
                carro.getId(), "cliente-mercado-pago", "cliente@example.com");

        Compra comPagamento = mercadoPagoPaymentService.prepararPagamento(reservada.getId());

        assertEquals(StatusCompra.AGUARDANDO_PAGAMENTO, comPagamento.getStatus());
        assertEquals("mp-payment-1", comPagamento.getMercadoPagoPaymentId());
        assertEquals("000201-pix-dinamico", comPagamento.getPixCopiaECola());
        assertEquals(reservada.getPixTxid(), api.idempotencyKey);
        assertEquals(reservada.getId().toString(), api.externalReference);
        assertEquals("http://localhost:8080/compras/webhook/mercado-pago?source_news=webhooks",
                api.notificationUrl);
        assertNotNull(api.dateOfExpiration);
        org.junit.jupiter.api.Assertions.assertTrue(api.dateOfExpiration.endsWith("-03:00"));
    }

    @Test
    @TestTransaction
    void expirationCancelsPendingProviderPaymentBeforeReleasingCar() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra reservada = persistenceService.reservar(
                carro.getId(), "cliente-expirando", "expirando@example.com");
        reservada.setExpiraEm(Instant.now().minusSeconds(1));

        mercadoPagoPaymentService.processarExpiracao(reservada.getId());

        assertEquals("cancelled", api.status);
        assertEquals(StatusCompra.EXPIRADA, reservada.getStatus());
        assertEquals(StatusVenda.DISPONIVEL, carro.getStatusVenda());
    }

    @Test
    @TestTransaction
    void approvedPaymentWinsRaceWithReservationExpiration() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra reservada = persistenceService.reservar(
                carro.getId(), "cliente-pago-no-limite", "pago@example.com");
        reservada.setExpiraEm(Instant.now().minusSeconds(1));
        api.status = "approved";

        mercadoPagoPaymentService.processarExpiracao(reservada.getId());

        assertEquals(StatusCompra.PAGA, reservada.getStatus());
        assertEquals(StatusVenda.VENDIDO, carro.getStatusVenda());
        assertNotNull(reservada.getMercadoPagoAprovadoEm());
    }

    private static class FakeMercadoPagoApi implements MercadoPagoApi {
        private String idempotencyKey;
        private String externalReference;
        private String notificationUrl;
        private String dateOfExpiration;
        private String status = "pending";

        @Override
        public PaymentResponse criar(String authorization, String idempotencyKey, PaymentRequest request) {
            this.idempotencyKey = idempotencyKey;
            externalReference = request.externalReference();
            notificationUrl = request.notificationUrl();
            dateOfExpiration = request.dateOfExpiration();
            return response(request.transactionAmount());
        }

        @Override
        public PaymentResponse buscar(String authorization, String paymentId) {
            return response(new java.math.BigDecimal("500.00"));
        }

        @Override
        public PaymentResponse atualizar(String authorization, String paymentId, PaymentUpdateRequest request) {
            status = request.status();
            return response(new java.math.BigDecimal("500.00"));
        }

        private PaymentResponse response(java.math.BigDecimal amount) {
            return new PaymentResponse(
                    "mp-payment-1",
                    status,
                    externalReference,
                    amount,
                    "BRL",
                    "pix",
                    status.equals("approved") ? Instant.now().toString() : null,
                    new PointOfInteraction(new TransactionData("000201-pix-dinamico")));
        }
    }
}
