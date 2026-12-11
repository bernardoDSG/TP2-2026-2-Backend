package br.unitins.repository;

import br.unitins.model.CompraExpiracaoOutbox;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CompraExpiracaoOutboxRepository implements PanacheRepository<CompraExpiracaoOutbox> {
}
