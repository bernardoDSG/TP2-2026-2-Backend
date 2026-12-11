package br.unitins.service;

import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.eclipse.microprofile.reactive.messaging.Metadata;
import org.jboss.logging.Logger;

import io.quarkus.scheduler.Scheduled;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.reactive.messaging.rabbitmq.OutgoingRabbitMQMetadata;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class CompraExpiracaoPublisher {

    private static final Logger LOG = Logger.getLogger(CompraExpiracaoPublisher.class);

    @Inject
    CompraExpiracaoOutboxService outboxService;

    @Inject
    @Channel("reservation-expiration")
    MutinyEmitter<String> emitter;

    @Scheduled(every = "1s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void publicarExpiracoesPendentes() {
        for (CompraExpiracaoOutboxService.EventoPendente evento : outboxService.listarPendentes(
                java.time.Instant.now())) {
            OutgoingRabbitMQMetadata metadata = new OutgoingRabbitMQMetadata.Builder()
                    .withRoutingKey("reservation.expiration")
                    .build();
            emitter.sendMessage(Message.of(evento.compraId().toString(), Metadata.of(metadata)))
                    .ifNoItem().after(java.time.Duration.ofSeconds(3))
                    .failWith(() -> new java.util.concurrent.TimeoutException(
                            "RabbitMQ did not acknowledge the reservation expiration event."))
                    .onFailure().call(failure -> Uni.createFrom().item(() -> {
                        outboxService.registrarFalha(evento.id());
                        LOG.warnf("Falha ao publicar expiração da reserva %d: %s",
                                evento.compraId(), failure.getMessage());
                        return evento.id();
                    }).runSubscriptionOn(Infrastructure.getDefaultWorkerPool()))
                    .await().indefinitely();
            outboxService.marcarPublicada(evento.id());
        }
    }
}
