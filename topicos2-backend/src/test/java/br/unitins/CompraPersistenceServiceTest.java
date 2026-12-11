package br.unitins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import br.unitins.model.Carro;
import br.unitins.model.Compra;
import br.unitins.model.StatusCompra;
import br.unitins.model.StatusVenda;
import br.unitins.repository.CarroRepository;
import br.unitins.service.CompraPersistenceService;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class CompraPersistenceServiceTest {

    @Inject
    CompraPersistenceService compraService;

    @Inject
    CarroRepository carroRepository;

    @Test
    @TestTransaction
    void manualConfirmationMarksPurchasePaidAndCarSold() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra pendente = compraService.reservar(carro.getId(), "cliente-teste", "cliente@example.com");

        assertEquals(StatusCompra.AGUARDANDO_PAGAMENTO, pendente.getStatus());
        assertNull(pendente.getPixCopiaECola());
        assertNotNull(pendente.getExpiraEm());
        assertEquals(new BigDecimal("500.00"), pendente.getValor());
        assertEquals(StatusVenda.RESERVADO, carro.getStatusVenda());

        Compra paga = compraService.confirmar(pendente.getId(), "admin-teste");

        assertEquals(StatusCompra.PAGA, paga.getStatus());
        assertEquals(StatusVenda.VENDIDO, carro.getStatusVenda());
        assertEquals("admin-teste", paga.getRevisadaPor());
        assertNotNull(paga.getRevisadaEm());
    }

    @Test
    @TestTransaction
    void approvedMercadoPagoPaymentMarksPurchasePaidAndCarSold() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra pendente = compraService.reservar(carro.getId(), "cliente-mp", "mp@example.com");
        Instant aprovadoEm = Instant.now();

        compraService.registrarPagamentoMercadoPago(
                pendente.getId(), "mp-payment-123", "approved", null);
        Compra paga = compraService.confirmarPagamentoMercadoPago(
                pendente.getId(), "mp-payment-123", aprovadoEm);

        assertEquals(StatusCompra.PAGA, paga.getStatus());
        assertEquals(StatusVenda.VENDIDO, carro.getStatusVenda());
        assertEquals("mp-payment-123", paga.getMercadoPagoPaymentId());
        assertEquals("approved", paga.getMercadoPagoStatus());
        assertEquals(aprovadoEm, paga.getMercadoPagoAprovadoEm());
    }

    @Test
    @TestTransaction
    void manualCancellationReleasesCarAndRecordsReviewer() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra pendente = compraService.reservar(carro.getId(), "cliente-teste", "cliente@example.com");

        Compra cancelada = compraService.cancelar(pendente.getId(), "admin-teste");

        assertEquals(StatusCompra.CANCELADA, cancelada.getStatus());
        assertEquals(StatusVenda.DISPONIVEL, carro.getStatusVenda());
        assertEquals("admin-teste", cancelada.getRevisadaPor());
        assertNotNull(cancelada.getRevisadaEm());
    }

    @Test
    @TestTransaction
    void customerCanCancelOwnPendingReservationAndReleaseCar() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra pendente = compraService.reservar(carro.getId(), "cliente-dono", "dono@example.com");

        Compra cancelada = compraService.cancelarPeloCliente(pendente.getId(), "cliente-dono");

        assertEquals(StatusCompra.CANCELADA, cancelada.getStatus());
        assertEquals(StatusVenda.DISPONIVEL, carro.getStatusVenda());
        assertEquals("cliente-dono", cancelada.getRevisadaPor());
    }

    @Test
    @TestTransaction
    void customerCannotCancelAnotherCustomersReservation() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra pendente = compraService.reservar(carro.getId(), "cliente-dono", "dono@example.com");

        assertThrows(jakarta.ws.rs.ForbiddenException.class,
                () -> compraService.cancelarPeloCliente(pendente.getId(), "outro-cliente"));
    }

    @Test
    @TestTransaction
    void expiredReservationReleasesCarAndOldExpirationCannotReleaseNewReservation() {
        Carro carro = carroRepository.find("nome", "Corolla").firstResult();
        Compra vencida = compraService.reservar(carro.getId(), "cliente-antigo", "antigo@example.com");
        vencida.setExpiraEm(Instant.now().minusSeconds(1));

        assertTrue(compraService.expirar(vencida.getId()));
        assertEquals(StatusCompra.EXPIRADA, vencida.getStatus());
        assertEquals(StatusVenda.DISPONIVEL, carro.getStatusVenda());

        Compra novaReserva = compraService.reservar(carro.getId(), "cliente-novo", "novo@example.com");

        assertEquals(StatusCompra.AGUARDANDO_PAGAMENTO, novaReserva.getStatus());
        assertFalse(compraService.expirar(vencida.getId()));
        assertEquals(StatusVenda.RESERVADO, carro.getStatusVenda());
    }

    @Test
    @TestTransaction
    void customerHistoryIncludesAllStatusesButOnlyTheirOwnReservations() {
        Carro paidCar = carroRepository.find("nome", "Corolla").firstResult();
        Carro cancelledCar = carroRepository.find("nome", "Onix").firstResult();
        Carro anotherCustomerCar = carroRepository.find("nome", "Civic").firstResult();
        Compra paid = compraService.reservar(paidCar.getId(), "cliente-a", "a@example.com");
        compraService.confirmar(paid.getId(), "admin-teste");
        Compra cancelled = compraService.reservar(cancelledCar.getId(), "cliente-a", "a@example.com");
        compraService.cancelar(cancelled.getId(), "admin-teste");
        compraService.reservar(anotherCustomerCar.getId(), "cliente-b", "b@example.com");

        List<Compra> purchases = compraService.listarDoComprador("cliente-a");

        assertEquals(2, purchases.size());
        assertTrue(purchases.stream().anyMatch(compra -> compra.getStatus() == StatusCompra.PAGA));
        assertTrue(purchases.stream().anyMatch(compra -> compra.getStatus() == StatusCompra.CANCELADA));
        assertTrue(purchases.stream().allMatch(compra -> compra.getCompradorSubject().equals("cliente-a")));
    }

    @Test
    @TestTransaction
    void administrationReservationsIncludePendingAndPaidButExcludeCancelled() {
        Carro paidCar = carroRepository.find("nome", "Corolla").firstResult();
        Carro pendingCar = carroRepository.find("nome", "Civic").firstResult();
        Carro cancelledCar = carroRepository.find("nome", "Onix").firstResult();

        Compra paid = compraService.reservar(paidCar.getId(), "cliente-pago", "pago@example.com");
        compraService.confirmar(paid.getId(), "admin-teste");
        Compra pending = compraService.reservar(pendingCar.getId(), "cliente-pendente", "pendente@example.com");
        Compra cancelled = compraService.reservar(cancelledCar.getId(), "cliente-cancelado", "cancelado@example.com");
        compraService.cancelar(cancelled.getId(), "admin-teste");

        List<Compra> reservations = compraService.listarParaAdministracao();

        assertTrue(reservations.stream().anyMatch(compra -> compra.getId().equals(paid.getId())
                && compra.getStatus() == StatusCompra.PAGA));
        assertTrue(reservations.stream().anyMatch(compra -> compra.getId().equals(pending.getId())
                && compra.getStatus() == StatusCompra.AGUARDANDO_PAGAMENTO));
        assertFalse(reservations.stream().anyMatch(compra -> compra.getId().equals(cancelled.getId())));
    }
}
