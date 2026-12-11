package br.unitins.service;

import java.time.Instant;
import java.util.List;

import br.unitins.model.CompraExpiracaoOutbox;
import br.unitins.repository.CompraExpiracaoOutboxRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CompraExpiracaoOutboxService {

    @Inject
    CompraExpiracaoOutboxRepository repository;

    @Transactional
    public List<EventoPendente> listarPendentes(Instant agora) {
        return repository.find(
                        "publicadaEm is null and proximaTentativaEm <= ?1 order by criadaEm",
                        agora)
                .page(0, 50)
                .list()
                .stream()
                .map(evento -> new EventoPendente(evento.getId(), evento.getCompra().getId()))
                .toList();
    }

    @Transactional
    public void marcarPublicada(Long eventoId) {
        repository.findByIdOptional(eventoId).ifPresent(evento -> {
            evento.setPublicadaEm(Instant.now());
        });
    }

    @Transactional
    public void registrarFalha(Long eventoId) {
        repository.findByIdOptional(eventoId).ifPresent(evento -> {
            evento.incrementarTentativas();
            long segundosAteProximaTentativa = Math.min(60, 1L << Math.min(evento.getTentativas(), 6));
            evento.setProximaTentativaEm(Instant.now().plusSeconds(segundosAteProximaTentativa));
        });
    }

    public record EventoPendente(Long id, Long compraId) {
    }
}
