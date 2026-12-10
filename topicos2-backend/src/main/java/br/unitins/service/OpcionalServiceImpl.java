package br.unitins.service;

import java.util.List;

import br.unitins.dto.OpcionalRequestDTO;
import br.unitins.model.Opcional;
import br.unitins.repository.OpcionalRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class OpcionalServiceImpl implements OpcionalService {

    @Inject
    OpcionalRepository opcionalRepository;

    @Override
    public List<Opcional> findAll() {
        return opcionalRepository.findAllOrdered();
    }

    @Override
    public Opcional findById(Long id) {
        return opcionalRepository.findByIdOptional(id)
                .orElseThrow(() -> new NotFoundException("Opcional não encontrado."));
    }

    @Override
    @Transactional
    public Opcional create(OpcionalRequestDTO dto) {
        String nome = dto.nome().trim();
        if (opcionalRepository.findByNomeIgnoreCase(nome) != null) {
            throw new WebApplicationException("Já existe um opcional com esse nome.", Response.Status.CONFLICT);
        }
        Opcional opcional = new Opcional();
        opcional.setNome(nome);
        opcionalRepository.persist(opcional);
        return opcional;
    }

    @Override
    @Transactional
    public Opcional update(Long id, OpcionalRequestDTO dto) {
        Opcional opcional = findById(id);
        String nome = dto.nome().trim();
        Opcional existente = opcionalRepository.findByNomeIgnoreCase(nome);
        if (existente != null && !existente.getId().equals(id)) {
            throw new WebApplicationException("Já existe um opcional com esse nome.", Response.Status.CONFLICT);
        }
        opcional.setNome(nome);
        return opcional;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Opcional opcional = findById(id);
        opcionalRepository.delete(opcional);
    }
}
