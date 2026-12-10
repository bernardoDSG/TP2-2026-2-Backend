package br.unitins.repository;

import java.util.ArrayList;
import java.util.List;

import br.unitins.model.Carro;
import br.unitins.model.StatusUso;
import br.unitins.model.StatusVenda;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CarroRepository implements PanacheRepository<Carro> {

    public long nextCodigoVeiculoSequenceValue() {
        return ((Number) getEntityManager()
                .createNativeQuery("select nextval('carro_codigo_veiculo_seq')")
                .getSingleResult())
                .longValue();
    }

    public PanacheQuery<Carro> findByNome(String nome) {
        return find("SELECT c FROM Carro c WHERE LOWER(c.nome) LIKE LOWER(?1)", "%" + nome + "%");
    }

    public PanacheQuery<Carro> findByStatusUso(StatusUso statusUso) {
        return find("SELECT c FROM Carro c WHERE c.statusUso = ?1 ORDER BY c.nome", statusUso);
    }

    public PanacheQuery<Carro> findByCor(Long corId) {
        return find("SELECT c FROM Carro c WHERE c.cor.id = ?1 ORDER BY c.nome", corId);
    }

    public PanacheQuery<Carro> findByMarca(Long marcaId) {
        return find("SELECT c FROM Carro c WHERE c.marca.id = ?1 ORDER BY c.nome", marcaId);
    }

    public PanacheQuery<Carro> findByCategoria(Long categoriaId) {
        return find("SELECT c FROM Carro c WHERE c.categoria.id = ?1 ORDER BY c.nome", categoriaId);
    }

    @Override
    public PanacheQuery<Carro> findAll() {
        
        return find("SELECT c FROM Carro c ORDER BY c.nome");
    }

    public List<Carro> findSimilares(Long carroId, Long categoriaId, int limit) {
        int maxResults = Math.max(1, Math.min(limit, 12));
        List<Carro> mesmaCategoria = find(
                "SELECT c FROM Carro c WHERE c.id <> ?1 AND c.statusVenda = ?2 AND c.categoria.id = ?3 ORDER BY c.preco ASC, c.id ASC",
                carroId, StatusVenda.DISPONIVEL, categoriaId)
                .page(0, maxResults)
                .list();
        List<Carro> resultado = new ArrayList<>(mesmaCategoria);
        if (resultado.size() < maxResults) {
            int faltando = maxResults - resultado.size();
            List<Carro> outros = find(
                    "SELECT c FROM Carro c WHERE c.id <> ?1 AND c.statusVenda = ?2 AND c.categoria.id <> ?3 ORDER BY c.preco ASC, c.id ASC",
                    carroId, StatusVenda.DISPONIVEL, categoriaId)
                    .page(0, faltando)
                    .list();
            resultado.addAll(outros);
        }
        return resultado;
    }
    
}
