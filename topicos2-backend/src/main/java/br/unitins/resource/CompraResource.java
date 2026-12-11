package br.unitins.resource;

import br.unitins.dto.CompraRequestDTO;
import br.unitins.dto.CompraResponseDTO;
import br.unitins.service.CompraService;
import br.unitins.dto.MercadoPagoWebhookDTO;
import br.unitins.service.MercadoPagoPaymentService;
import br.unitins.service.MercadoPagoWebhookSignatureValidator;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

@Path("/compras")
@PermitAll
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CompraResource {

    private static final Logger LOG = Logger.getLogger(CompraResource.class);

    @Inject
    CompraService compraService;

    @Inject
    SecurityIdentity identity;

    @Inject
    MercadoPagoPaymentService mercadoPagoPaymentService;

    @Inject
    MercadoPagoWebhookSignatureValidator webhookSignatureValidator;

    @ConfigProperty(name = "mercadopago.webhook-secret", defaultValue = "__UNCONFIGURED__")
    String webhookSecret;

    @POST
    @Path("/webhook/mercado-pago")
    @PermitAll
    public Response receberWebhook(
            MercadoPagoWebhookDTO payload,
            @QueryParam("type") String queryType,
            @QueryParam("data.id") String queryPaymentId,
            @HeaderParam("x-signature") String signature,
            @HeaderParam("x-request-id") String requestId) {
        String bodyType = payload == null ? null : payload.type();
        if (queryType != null && bodyType != null
                && !queryType.equalsIgnoreCase(bodyType)) {
            throw new jakarta.ws.rs.BadRequestException("Tipo de notificação divergente.");
        }
        if (!"payment".equalsIgnoreCase(queryType)
                && !"payment".equalsIgnoreCase(bodyType)) {
            return Response.ok().build();
        }
        String bodyPaymentId = payload == null || payload.data() == null ? null : payload.data().id();
        String trimmedQueryId = queryPaymentId == null ? null : queryPaymentId.trim();
        String trimmedBodyId = bodyPaymentId == null ? null : bodyPaymentId.trim();
        String paymentId = (trimmedQueryId != null && !trimmedQueryId.isBlank()) ? trimmedQueryId : trimmedBodyId;
        if (paymentId == null || paymentId.isBlank()
                || (trimmedQueryId != null && !trimmedQueryId.isBlank()
                        && trimmedBodyId != null && !trimmedBodyId.isBlank()
                        && !trimmedQueryId.equalsIgnoreCase(trimmedBodyId))) {
            throw new jakarta.ws.rs.BadRequestException("Identificador de pagamento inválido.");
        }
        String secret = webhookSecret == null ? null : webhookSecret.trim();
        if (!webhookSignatureValidator.isValid(signature, requestId, paymentId, secret)) {
            LOG.warnf("Webhook Mercado Pago rejeitado para paymentId=%s (hasSignature=%s, hasRequestId=%s).",
                    paymentId, signature != null && !signature.isBlank(), requestId != null && !requestId.isBlank());
            throw new jakarta.ws.rs.NotAuthorizedException("Assinatura do webhook inválida.");
        }
        mercadoPagoPaymentService.receberNotificacao(paymentId);
        return Response.ok().build();
    }

    @GET
    @Path("/minhas")
    @RolesAllowed("CLIENTE")
    public Response listarMinhas() {
        return Response.ok(compraService.listarDoComprador(subject()))
                .header("Cache-Control", "no-store")
                .build();
    }

    @POST
    @RolesAllowed("CLIENTE")
    public Response criar(@Valid CompraRequestDTO request) {
        CompraResponseDTO compra = compraService.criar(
                request.carroId(),
                subject(),
                email());
        return Response.ok(compra).header("Cache-Control", "no-store").build();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({ "CLIENTE", "ADMIN" })
    public Response buscar(@PathParam("id") Long id) {
        CompraResponseDTO compra = compraService.buscar(id, subject(), identity.hasRole("ADMIN"));
        return Response.ok(compra).header("Cache-Control", "no-store").build();
    }

    @GET
    @Path("/admin")
    @RolesAllowed("ADMIN")
    public Response listarParaAdministracao() {
        return Response.ok(compraService.listarParaAdministracao())
                .header("Cache-Control", "no-store")
                .build();
    }

    @POST
    @Path("/{id}/confirmar")
    @RolesAllowed("ADMIN")
    public Response confirmar(@PathParam("id") Long id) {
        return Response.ok(compraService.confirmar(id, subject()))
                .header("Cache-Control", "no-store")
                .build();
    }

    @POST
    @Path("/{id}/cancelar")
    @RolesAllowed({ "ADMIN", "CLIENTE" })
    public Response cancelar(@PathParam("id") Long id) {
        if (identity.hasRole("ADMIN")) {
            return Response.ok(compraService.cancelar(id, subject()))
                    .header("Cache-Control", "no-store")
                    .build();
        }
        return Response.ok(compraService.cancelarPeloCliente(id, subject()))
                .header("Cache-Control", "no-store")
                .build();
    }

    private String subject() {
        String subject = claim("sub");
        if (subject == null || subject.isBlank()) {
            subject = identity.getPrincipal().getName();
        }
        return subject;
    }

    private String email() {
        String email = claim("email");
        if (email == null || email.isBlank()) {
            String username = claim("preferred_username");
            if (username != null && username.matches("[^\\s@]+@[^\\s@]+")) {
                email = username;
            }
        }
        if (email == null || email.isBlank()) {
            throw new jakarta.ws.rs.BadRequestException(
                    "A sessão não contém e-mail para iniciar um pagamento Pix.");
        }
        return email;
    }

    private String claim(String name) {
        if (identity.getPrincipal() instanceof JsonWebToken token) {
            String value = token.getClaim(name);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return identity.getAttribute(name);
    }
}
