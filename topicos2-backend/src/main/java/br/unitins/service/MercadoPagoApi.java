package br.unitins.service;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/v1/payments")
@RegisterRestClient(configKey = "mercado-pago")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public interface MercadoPagoApi {

    @POST
    PaymentResponse criar(
            @HeaderParam("Authorization") String authorization,
            @HeaderParam("X-Idempotency-Key") String idempotencyKey,
            PaymentRequest request);

    @GET
    @Path("/{id}")
    PaymentResponse buscar(
            @HeaderParam("Authorization") String authorization,
            @PathParam("id") String paymentId);

    @PUT
    @Path("/{id}")
    PaymentResponse atualizar(
            @HeaderParam("Authorization") String authorization,
            @PathParam("id") String paymentId,
            PaymentUpdateRequest request);

    record PaymentRequest(
            @JsonProperty("transaction_amount") BigDecimal transactionAmount,
            String description,
            @JsonProperty("payment_method_id") String paymentMethodId,
            @JsonProperty("external_reference") String externalReference,
            @JsonProperty("notification_url") String notificationUrl,
            @JsonProperty("date_of_expiration") String dateOfExpiration,
            Payer payer) {
    }

    record Payer(String email) {
    }

    record PaymentUpdateRequest(String status) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PaymentResponse(
            String id,
            String status,
            @JsonProperty("external_reference") String externalReference,
            @JsonProperty("transaction_amount") BigDecimal transactionAmount,
            @JsonProperty("currency_id") String currencyId,
            @JsonProperty("payment_method_id") String paymentMethodId,
            @JsonProperty("date_approved") String dateApproved,
            @JsonProperty("point_of_interaction") PointOfInteraction pointOfInteraction) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PointOfInteraction(
            @JsonProperty("transaction_data") TransactionData transactionData) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TransactionData(
            @JsonProperty("qr_code") String qrCode) {
    }
}
