package br.unitins.service;

import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import br.unitins.model.Compra;
import br.unitins.model.StatusCompra;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
public class MercadoPagoPaymentService {

    private static final Logger LOG = Logger.getLogger(MercadoPagoPaymentService.class);
    private static final String NOT_CONFIGURED = "__UNCONFIGURED__";

    @Inject
    @RestClient
    MercadoPagoApi api;

    @Inject
    CompraPersistenceService persistenceService;

    @ConfigProperty(name = "mercadopago.access-token", defaultValue = NOT_CONFIGURED)
    String accessToken;

    @ConfigProperty(name = "mercadopago.webhook-url", defaultValue = NOT_CONFIGURED)
    String webhookUrl;

    @ConfigProperty(name = "mercadopago.webhook-secret", defaultValue = NOT_CONFIGURED)
    String webhookSecret;

    @ConfigProperty(name = "quarkus.profile", defaultValue = "dev")
    String profile;

    public Compra prepararPagamento(Long compraId) {
        CompraPersistenceService.CompraPagamento compra = buscarPendente(compraId);
        if (compra == null) {
            return carregarCompra(compraId);
        }
        if (compra.expiraEm() != null && !compra.expiraEm().isAfter(Instant.now())) {
            processarExpiracao(compraId);
            return carregarCompra(compraId);
        }
        if (compra.mercadoPagoPaymentId() != null && compra.pixCopiaECola() != null) {
            return carregarCompra(compraId);
        }

        MercadoPagoApi.PaymentResponse pagamento = compra.mercadoPagoPaymentId() == null
                ? criarPagamento(compra)
                : buscarPagamento(compra.mercadoPagoPaymentId());
        if ("approved".equals(pagamento.status())) {
            confirmarAprovacao(compra, pagamento);
        } else {
            registrarPagamento(compra, pagamento);
            if (isFinalizadoSemPagamento(pagamento.status())) {
                throw indisponivel(
                        "O pagamento foi encerrado pelo Mercado Pago. Atualize a reserva para tentar novamente.");
            }
            if (isBlank(qrCode(pagamento))) {
                throw indisponivel("O Mercado Pago não retornou o código Pix do pagamento.");
            }
        }
        return carregarCompra(compraId);
    }

    public void processarExpiracao(Long compraId) {
        CompraPersistenceService.CompraPagamento compra = buscarPendente(compraId);
        if (compra == null || compra.expiraEm() == null || compra.expiraEm().isAfter(Instant.now())) {
            return;
        }

        MercadoPagoApi.PaymentResponse pagamento = compra.mercadoPagoPaymentId() == null
                ? criarPagamento(compra)
                : buscarPagamento(compra.mercadoPagoPaymentId());
        if ("approved".equals(pagamento.status())) {
            confirmarAprovacao(compra, pagamento);
            return;
        }
        registrarPagamento(compra, pagamento);
        if (isFinalizadoSemPagamento(pagamento.status())) {
            persistenceService.expirar(compraId);
            return;
        }

        pagamento = cancelarNoProvedor(compraId, pagamento);
        if ("approved".equals(pagamento.status())) {
            confirmarAprovacao(compra, pagamento);
        } else {
            registrarPagamento(compra, pagamento);
            if (isFinalizadoSemPagamento(pagamento.status())) {
                persistenceService.expirar(compraId);
            } else {
                throw indisponivel(
                        "O Mercado Pago ainda não confirmou o cancelamento; a reserva permanece bloqueada.");
            }
        }
    }

    public Compra cancelarReserva(Long compraId, String actor, boolean cliente) {
        CompraPersistenceService.CompraPagamento compra = persistenceService.buscarParaPagamento(compraId);
        if (compra == null) throw new NotFoundException("Compra não encontrada.");
        if (compra.status() == StatusCompra.CANCELADA) return carregarCompra(compraId);
        if (compra.status() != StatusCompra.AGUARDANDO_PAGAMENTO) {
            throw new WebApplicationException("Esta reserva não pode ser cancelada.",
                    Response.Status.CONFLICT);
        }
        if (compra.expiraEm() != null && !compra.expiraEm().isAfter(Instant.now())) {
            processarExpiracao(compraId);
            throw new WebApplicationException("O prazo da reserva terminou.",
                    Response.Status.CONFLICT);
        }
        MercadoPagoApi.PaymentResponse pagamento = compra.mercadoPagoPaymentId() == null
                ? criarPagamento(compra)
                : buscarPagamento(compra.mercadoPagoPaymentId());
        if ("approved".equals(pagamento.status())) {
            confirmarAprovacao(compra, pagamento);
            throw new WebApplicationException("O Mercado Pago já confirmou o pagamento; a reserva foi concluída.",
                    Response.Status.CONFLICT);
        }
        registrarPagamento(compra, pagamento);
        if (!isFinalizadoSemPagamento(pagamento.status())) {
            pagamento = cancelarNoProvedor(compraId, pagamento);
            if ("approved".equals(pagamento.status())) {
                confirmarAprovacao(compra, pagamento);
                throw new WebApplicationException(
                        "O Mercado Pago já confirmou o pagamento; a reserva foi concluída.",
                        Response.Status.CONFLICT);
            }
            registrarPagamento(compra, pagamento);
        }
        if (!isFinalizadoSemPagamento(pagamento.status())) {
            throw indisponivel(
                    "O Mercado Pago ainda não confirmou o cancelamento; a reserva permanece bloqueada.");
        }
        if (cliente) {
            return persistenceService.cancelarPeloCliente(compraId, actor);
        }
        return persistenceService.cancelar(compraId, actor);
    }

    public Compra confirmarPagamento(Long compraId) {
        CompraPersistenceService.CompraPagamento compra = buscarPendente(compraId);
        if (compra == null) {
            Compra atual = carregarCompra(compraId);
            if (atual.getStatus() == StatusCompra.PAGA) return atual;
            throw new WebApplicationException("A reserva não está aguardando pagamento.",
                    Response.Status.CONFLICT);
        }
        if (compra.mercadoPagoPaymentId() == null) {
            throw new WebApplicationException("A compra ainda não possui pagamento Mercado Pago.",
                    Response.Status.CONFLICT);
        }
        MercadoPagoApi.PaymentResponse pagamento = buscarPagamento(compra.mercadoPagoPaymentId());
        if (!"approved".equals(pagamento.status())) {
            registrarPagamento(compra, pagamento);
            throw new WebApplicationException("O Mercado Pago ainda não confirmou o pagamento.",
                    Response.Status.CONFLICT);
        }
        return confirmarAprovacao(compra, pagamento);
    }

    public void receberNotificacao(String paymentId) {
        MercadoPagoApi.PaymentResponse pagamento = buscarPagamento(paymentId);
        Long compraId = parseCompraId(pagamento.externalReference());
        if (compraId == null) {
            LOG.warnf("Notificação do Mercado Pago sem referência de compra válida; pagamento %s ignorado.",
                    paymentId);
            return;
        }
        CompraPersistenceService.CompraPagamento compra = buscarPendente(compraId);
        if (compra == null) {
            Compra existente = persistenceService.buscarPorMercadoPagoPaymentId(paymentId);
            if (existente == null) {
                LOG.warnf("Notificação do Mercado Pago sem compra local; pagamento %s ignorado.", paymentId);
                return;
            }
            compra = persistenceService.buscarParaPagamento(existente.getId());
        }
        validarPagamento(compra, pagamento);
        if ("approved".equals(pagamento.status())) {
            try {
                confirmarAprovacao(compra, pagamento);
            } catch (WebApplicationException exception) {
                if (exception.getResponse() == null
                        || exception.getResponse().getStatus() != Response.Status.CONFLICT.getStatusCode()) {
                    throw exception;
                }
                LOG.errorf("Pagamento %s foi aprovado após a reserva %d ser encerrada; requer reconciliação.",
                        paymentId, compraId);
            }
        } else {
            registrarPagamento(compra, pagamento);
        }
    }

    private CompraPersistenceService.CompraPagamento buscarPendente(Long compraId) {
        CompraPersistenceService.CompraPagamento compra = persistenceService.buscarParaPagamento(compraId);
        if (compra == null) throw new NotFoundException("Compra não encontrada.");
        return compra.status() == StatusCompra.AGUARDANDO_PAGAMENTO ? compra : null;
    }

    private Compra carregarCompra(Long compraId) {
        if (persistenceService.buscarParaPagamento(compraId) == null) {
            throw new NotFoundException("Compra não encontrada.");
        }
        return persistenceService.buscarAutorizada(compraId, "", true);
    }

    private MercadoPagoApi.PaymentResponse criarPagamento(
            CompraPersistenceService.CompraPagamento compra) {
        verificarConfiguracao();
        String expiracao = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxxx", Locale.ROOT)
                .format(Instant.now().plusSeconds(35 * 60L).atOffset(ZoneOffset.ofHours(-3)));
        MercadoPagoApi.PaymentRequest request = new MercadoPagoApi.PaymentRequest(
                compra.valor(),
                "Taxa de reserva do veículo " + compra.id(),
                "pix",
                compra.id().toString(),
                notificationUrl(),
                expiracao,
                new MercadoPagoApi.Payer(compra.compradorEmail()));
        try {
            return api.criar(authorization(), compra.pixTxid(), request);
        } catch (WebApplicationException | jakarta.ws.rs.ProcessingException exception) {
            logProviderFailure("criar pagamento", compra.id(), null, exception);
            throw indisponivel(
                    "Não foi possível criar o pagamento no Mercado Pago. A reserva permanece ativa para nova tentativa.");
        }
    }

    private MercadoPagoApi.PaymentResponse buscarPagamento(String paymentId) {
        verificarConfiguracao();
        try {
            MercadoPagoApi.PaymentResponse pagamento = api.buscar(authorization(), paymentId);
            if (pagamento == null || isBlank(pagamento.id()) || !paymentId.equals(pagamento.id())) {
                LOG.errorf("Mercado Pago retornou um identificador divergente (solicitado=%s, retornado=%s).",
                        paymentId, pagamento == null ? null : pagamento.id());
                throw indisponivel("O Mercado Pago retornou um pagamento diferente do solicitado.");
            }
            return pagamento;
        } catch (WebApplicationException | jakarta.ws.rs.ProcessingException exception) {
            logProviderFailure("consultar pagamento", null, paymentId, exception);
            throw indisponivel("Não foi possível consultar o pagamento no Mercado Pago.");
        }
    }

    private MercadoPagoApi.PaymentResponse cancelarNoProvedor(
            Long compraId,
            MercadoPagoApi.PaymentResponse pagamento) {
        verificarConfiguracao();
        try {
            return api.atualizar(authorization(), pagamento.id(),
                    new MercadoPagoApi.PaymentUpdateRequest("cancelled"));
        } catch (WebApplicationException | jakarta.ws.rs.ProcessingException exception) {
            logProviderFailure("cancelar pagamento", compraId, pagamento.id(), exception);
            LOG.warnf("Mercado Pago não confirmou o cancelamento da compra %d; consultando o pagamento.",
                    compraId);
            return buscarPagamento(pagamento.id());
        }
    }

    private void registrarPagamento(
            CompraPersistenceService.CompraPagamento compra,
            MercadoPagoApi.PaymentResponse pagamento) {
        validarPagamento(compra, pagamento);
        persistenceService.registrarPagamentoMercadoPago(
                compra.id(), pagamento.id(), pagamento.status(), qrCode(pagamento));
    }

    private void validarPagamento(
            CompraPersistenceService.CompraPagamento compra,
            MercadoPagoApi.PaymentResponse pagamento) {
        if (pagamento == null || isBlank(pagamento.id())
                || !compra.id().toString().equals(pagamento.externalReference())
                || pagamento.transactionAmount() == null
                || pagamento.transactionAmount().compareTo(compra.valor()) != 0
                || !"BRL".equals(pagamento.currencyId())
                || !"pix".equalsIgnoreCase(pagamento.paymentMethodId())
                || isBlank(pagamento.status())) {
            LOG.errorf("Resposta do Mercado Pago não corresponde à compra %d.", compra.id());
            throw indisponivel("Os dados retornados pelo Mercado Pago não correspondem à reserva.");
        }
    }

    private Compra confirmarAprovacao(
            CompraPersistenceService.CompraPagamento compra,
            MercadoPagoApi.PaymentResponse pagamento) {
        validarPagamento(compra, pagamento);
        Instant aprovadoEm = parseInstant(pagamento.dateApproved());
        return persistenceService.confirmarPagamentoMercadoPago(compra.id(), pagamento.id(), aprovadoEm);
    }

    private Instant parseInstant(String value) {
        if (isBlank(value)) return Instant.now();
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (java.time.format.DateTimeParseException exception) {
            throw indisponivel("O Mercado Pago retornou uma data de aprovação inválida.");
        }
    }

    private Long parseCompraId(String externalReference) {
        if (isBlank(externalReference)) return null;
        try {
            return Long.valueOf(externalReference);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String qrCode(MercadoPagoApi.PaymentResponse pagamento) {
        if (pagamento.pointOfInteraction() == null
                || pagamento.pointOfInteraction().transactionData() == null) {
            return null;
        }
        return pagamento.pointOfInteraction().transactionData().qrCode();
    }

    private boolean isFinalizadoSemPagamento(String status) {
        return "cancelled".equals(status) || "rejected".equals(status) || "refunded".equals(status);
    }

    private String authorization() {
        return "Bearer " + trimmed(accessToken);
    }

    private String notificationUrl() {
        String configuredUrl = trimmed(webhookUrl);
        if (configuredUrl.contains("source_news=")) {
            return configuredUrl;
        }
        return configuredUrl + (configuredUrl.contains("?") ? "&" : "?") + "source_news=webhooks";
    }

    private void verificarConfiguracao() {
        String token = trimmed(accessToken);
        String secret = trimmed(webhookSecret);
        String url = trimmed(webhookUrl);
        if (isBlank(token) || NOT_CONFIGURED.equals(token)
                || isBlank(secret) || NOT_CONFIGURED.equals(secret)
                || isBlank(url) || NOT_CONFIGURED.equals(url)) {
            throw indisponivel(
                    "Mercado Pago indisponível: configure as credenciais e a URL pública do webhook no backend.");
        }
        try {
            URI uri = URI.create(url);
            if (!uri.isAbsolute() || uri.getHost() == null) throw new IllegalArgumentException();
            if ("prod".equals(profile) && !"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw indisponivel(
                    "MERCADOPAGO_WEBHOOK_URL deve ser absoluta e usar HTTPS em produção.");
        }
    }

    private void logProviderFailure(String action, Long compraId, String paymentId, Exception exception) {
        String details = exception.getMessage();
        if (exception instanceof WebApplicationException webEx && webEx.getResponse() != null) {
            int status = webEx.getResponse().getStatus();
            String body = null;
            try {
                if (webEx.getResponse().hasEntity()) {
                    body = webEx.getResponse().readEntity(String.class);
                    if (body != null && body.length() > 500) {
                        body = body.substring(0, 500) + "...";
                    }
                }
            } catch (RuntimeException ignored) {
                body = null;
            }
            details = "HTTP " + status + (isBlank(body) ? "" : " body=" + body);
        } else if (exception.getCause() != null) {
            details = exception.getCause().getClass().getSimpleName() + ": " + exception.getCause().getMessage();
        }
        LOG.errorf("Falha ao %s no Mercado Pago (compra=%s, paymentId=%s): %s",
                action, compraId, paymentId, details);
    }

    private String trimmed(String value) {
        return value == null ? null : value.trim();
    }

    private WebApplicationException indisponivel(String mensagem) {
        return new WebApplicationException(mensagem, Response.Status.SERVICE_UNAVAILABLE);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
