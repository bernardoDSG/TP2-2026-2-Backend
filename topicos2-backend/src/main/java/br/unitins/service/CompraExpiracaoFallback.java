package br.unitins.service;

import java.time.Instant;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class CompraExpiracaoFallback {

    @Inject
    CompraPersistenceService compraPersistenceService;

    @Inject
    MercadoPagoPaymentService mercadoPagoPaymentService;

    @Scheduled(every = "5s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void expirarReservasVencidas() {
        for (Long compraId : compraPersistenceService.listarReservasVencidas(Instant.now())) {
            mercadoPagoPaymentService.processarExpiracao(compraId);
        }
    }
}
