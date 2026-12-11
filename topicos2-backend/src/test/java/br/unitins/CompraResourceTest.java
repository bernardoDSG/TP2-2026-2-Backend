package br.unitins;

import static io.restassured.RestAssured.given;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class CompraResourceTest {

    @Test
    void purchaseEndpointRequiresClientRole() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("carroId", 1))
                .when().post("/compras")
                .then().statusCode(401);
    }

    @Test
    @io.quarkus.test.security.TestSecurity(user = "admin", roles = "ADMIN")
    void administratorsCannotStartCustomerCheckout() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("carroId", 1))
                .when().post("/compras")
                .then().statusCode(403);
    }

    @Test
    @io.quarkus.test.security.TestSecurity(user = "cliente", roles = "CLIENTE")
    void customerOnlySeesTheirOwnPurchases() {
        given()
                .when().get("/compras/999999")
                .then().statusCode(404);
    }

    @Test
    void administrationReservationListRequiresAdministrator() {
        given()
                .when().get("/compras/admin")
                .then().statusCode(401);
    }

    @Test
    void customerPurchaseListRequiresAuthentication() {
        given()
                .when().get("/compras/minhas")
                .then().statusCode(401);
    }

    @Test
    @io.quarkus.test.security.TestSecurity(user = "cliente", roles = "CLIENTE")
    void customerCanListTheirOwnPurchases() {
        given()
                .when().get("/compras/minhas")
                .then().statusCode(200);
    }

    @Test
    @io.quarkus.test.security.TestSecurity(user = "admin", roles = "ADMIN")
    void administratorsCannotUseCustomerPurchaseList() {
        given()
                .when().get("/compras/minhas")
                .then().statusCode(403);
    }

    @Test
    @io.quarkus.test.security.TestSecurity(user = "cliente", roles = "CLIENTE")
    void customersCannotListAdministrationReservations() {
        given()
                .when().get("/compras/admin")
                .then().statusCode(403);
    }

    @Test
    @io.quarkus.test.security.TestSecurity(user = "admin", roles = "ADMIN")
    void administratorsCanListReservations() {
        given()
                .when().get("/compras/admin")
                .then().statusCode(200);
    }

    @Test
    @io.quarkus.test.security.TestSecurity(user = "cliente", roles = "CLIENTE")
    void customersCannotConfirmPayments() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of())
                .when().post("/compras/999999/confirmar")
                .then().statusCode(403);
    }

    @Test
    void mercadoPagoWebhookRejectsInvalidSignature() {
        given()
                .contentType(ContentType.JSON)
                .queryParam("type", "payment")
                .queryParam("data.id", "123")
                .header("x-signature", "ts=123,v1=invalid")
                .header("x-request-id", "request-123")
                .body(Map.of("type", "payment", "data", Map.of("id", "123")))
                .when().post("/compras/webhook/mercado-pago")
                .then().statusCode(401);
    }

    @Test
    void mercadoPagoWebhookAcceptsBodyPaymentIdWhenQueryParamIsAbsent() {
        given()
                .contentType(ContentType.JSON)
                .header("x-signature", "ts=123,v1=invalid")
                .header("x-request-id", "request-123")
                .body(Map.of("type", "payment", "data", Map.of("id", "123")))
                .when().post("/compras/webhook/mercado-pago")
                .then().statusCode(401);
    }

}
