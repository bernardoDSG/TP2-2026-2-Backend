package br.unitins.service;

import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class CompraExpiracaoConsumer {

    private static final Logger LOG = Logger.getLogger(CompraExpiracaoConsumer.class);

    @Inject
    MercadoPagoPaymentService mercadoPagoPaymentService;

    @Incoming("reservation-expired")
    @Blocking
    public void processar(String compraIdMessage) {
        final Long compraId;
        try {
            compraId = Long.valueOf(compraIdMessage);
        } catch (NumberFormatException exception) {
            LOG.errorf("Mensagem de expiração inválida recebida do RabbitMQ: %s", compraIdMessage);
            throw exception;
        }
        mercadoPagoPaymentService.processarExpiracao(compraId);
    }
}
