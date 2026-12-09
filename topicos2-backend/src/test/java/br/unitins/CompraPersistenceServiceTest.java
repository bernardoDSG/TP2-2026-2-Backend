package br.unitins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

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
        assertNotNull(pendente.getPixCopiaECola());
        assertEquals(StatusVenda.RESERVADO, carro.getStatusVenda());

        Compra paga = compraService.confirmar(pendente.getId(), "admin-teste");

        assertEquals(StatusCompra.PAGA, paga.getStatus());
        assertEquals(StatusVenda.VENDIDO, carro.getStatusVenda());
        assertEquals("admin-teste", paga.getRevisadaPor());
        assertNotNull(paga.getRevisadaEm());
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
    void customerPurchaseHistoryOnlyIncludesTheirOwnOrders() {
        Carro firstCar = carroRepository.find("nome", "Corolla").firstResult();
        Carro secondCar = carroRepository.find("nome", "Civic").firstResult();
        Compra firstPurchase = compraService.reservar(firstCar.getId(), "cliente-a", "a@example.com");
        compraService.reservar(secondCar.getId(), "cliente-b", "b@example.com");

        List<Compra> purchases = compraService.listarDoComprador("cliente-a");

        assertEquals(1, purchases.size());
        assertEquals(firstPurchase.getId(), purchases.getFirst().getId());
        assertEquals("cliente-a", purchases.getFirst().getCompradorSubject());
    }
}
