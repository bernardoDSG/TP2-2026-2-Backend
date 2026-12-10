package br.unitins.repository;

import java.util.List;

import br.unitins.model.Opcional;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class OpcionalRepository implements PanacheRepository<Opcional> {

    public Opcional findByNomeIgnoreCase(String nome) {
        return find("LOWER(nome) = LOWER(?1)", nome).firstResult();
    }

    public List<Opcional> findAllOrdered() {
        return find("ORDER BY nome").list();
    }
}
