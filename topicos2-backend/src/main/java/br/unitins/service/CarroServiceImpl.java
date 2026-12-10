package br.unitins.service;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import br.unitins.dto.CarroImagemResponseDTO;
import br.unitins.dto.CarroRequestDTO;
import br.unitins.model.Carro;
import br.unitins.model.CarroImagem;
import br.unitins.model.Categoria;
import br.unitins.model.Cor;
import br.unitins.model.Marca;
import br.unitins.model.Opcional;
import br.unitins.model.StatusUso;
import br.unitins.repository.CarroRepository;
import br.unitins.repository.CarroImagemRepository;
import br.unitins.repository.CompraRepository;
import br.unitins.repository.CategoriaRepository;
import br.unitins.repository.CorRepository;
import br.unitins.repository.MarcaRepository;
import br.unitins.repository.OpcionalRepository;
import br.unitins.repository.VagaRepository;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class CarroServiceImpl implements CarroService {

    @Inject
    CarroRepository carroRepository;

    @Inject
    CarroImagemRepository carroImagemRepository;

    @Inject
    ObjectStorageService objectStorageService;

    @Inject
    CorRepository corRepository;

    @Inject
    MarcaRepository marcaRepository;

    @Inject
    CategoriaRepository categoriaRepository;

    @Inject
    VagaRepository vagaRepository;

    @Inject
    CompraRepository compraRepository;

    @Inject
    OpcionalRepository opcionalRepository;

    @Override
    public List<Carro> findAll(Integer page, Integer pageSize) {
        PanacheQuery<Carro> query = null;

        query = carroRepository.findAll().page(page, pageSize);
        return query.list();
    }

    @Override
    public List<Carro> findByNome(String nome, Integer page, Integer pageSize) {
        return carroRepository.findByNome(nome).page(page, pageSize).list();
    }

    @Override
    public List<Carro> findByStatusUso(StatusUso statusUso, Integer page, Integer pageSize) {
        return carroRepository.findByStatusUso(statusUso).page(page, pageSize).list();
    }

    @Override
    public List<Carro> findByCor(Long corId, Integer page, Integer pageSize) {
        return carroRepository.findByCor(corId).page(page, pageSize).list();
    }

    @Override
    public List<Carro> findByMarca(Long marcaId, Integer page, Integer pageSize) {
        return carroRepository.findByMarca(marcaId).page(page, pageSize).list();
    }

    @Override
    public List<Carro> findByCategoria(Long categoriaId, Integer page, Integer pageSize) {
        return carroRepository.findByCategoria(categoriaId).page(page, pageSize).list();
    }

    @Override
    @Transactional
    public Carro create(CarroRequestDTO dto) {
        Carro carro = new Carro();
        aplicarDados(carro, dto);
        carro.setCodigoVeiculo(String.format(
                Locale.ROOT, "CAR-%06d", carroRepository.nextCodigoVeiculoSequenceValue()));
        carroRepository.persist(carro);
        return carro;
    }

    @Override
    public Carro findById(Long id) {
        return carroRepository.findByIdOptional(id).orElseThrow(() -> new NotFoundException("Carro não encontrado."));
    }

    @Override
    public List<Carro> findSimilares(Long id, int limit) {
        Carro carro = findById(id);
        return carroRepository.findSimilares(carro.getId(), carro.getCategoria().getId(), limit);
    }

    @Override
    public CarroImagemResponseDTO findImagem(Long id) {
        if (carroRepository.findById(id) == null) throw new NotFoundException("Carro não encontrado.");
        CarroImagem imagem = carroImagemRepository.find("carro.id", id).firstResult();
        if (imagem == null) throw new NotFoundException("Este carro não possui imagem.");
        return new CarroImagemResponseDTO(
                imagem.getContentType(),
                objectStorageService.getObject(imagem.getObjectKey()));
    }

    @Override
    @Transactional
    public void saveImagem(Long id, byte[] dados, String contentType) {
        Carro carro = buscarParaAlterarImagem(id);
        validateImage(dados, contentType);
        CarroImagem imagem = carroImagemRepository.find("carro.id", id).firstResult();
        if (imagem == null) {
            imagem = new CarroImagem();
            imagem.setCarro(carro);
        }
        String objectKey = "carros/" + id + "/imagem";
        objectStorageService.putObject(objectKey, dados, contentType);
        imagem.setContentType(contentType);
        imagem.setObjectKey(objectKey);
        if (imagem.getId() == null) carroImagemRepository.persist(imagem);
        carro.setPossuiImagem(true);
    }

    @Override
    @Transactional
    public void deleteImagem(Long id) {
        Carro carro = buscarParaAlterarImagem(id);
        CarroImagem imagem = carroImagemRepository.find("carro.id", id).firstResult();
        if (imagem != null) {
            objectStorageService.deleteObject(imagem.getObjectKey());
            carroImagemRepository.delete(imagem);
        }
        carro.setPossuiImagem(false);
    }

    private void validateImage(byte[] dados, String contentType) {
        if (dados == null || dados.length == 0 || dados.length > 5 * 1024 * 1024) {
            throw new WebApplicationException("A imagem deve ter no máximo 5 MB.", Response.Status.BAD_REQUEST);
        }
        boolean validImage = contentType != null && switch (contentType) {
            case "image/jpeg" -> dados.length >= 3 && (dados[0] & 0xff) == 0xff
                    && (dados[1] & 0xff) == 0xd8 && (dados[2] & 0xff) == 0xff;
            case "image/png" -> dados.length >= 8 && (dados[0] & 0xff) == 0x89
                    && dados[1] == 0x50 && dados[2] == 0x4e && dados[3] == 0x47
                    && dados[4] == 0x0d && dados[5] == 0x0a && dados[6] == 0x1a && dados[7] == 0x0a;
            case "image/gif" -> dados.length >= 6 && new String(dados, 0, 6, java.nio.charset.StandardCharsets.US_ASCII).matches("GIF87a|GIF89a");
            case "image/webp" -> dados.length >= 12
                    && new String(dados, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                    && new String(dados, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP");
            default -> false;
        };
        if (!validImage) throw new BadRequestException("Envie uma imagem JPEG, PNG, GIF ou WebP válida.");
    }

    @Override
    @Transactional 
    public void update(Long id, CarroRequestDTO dto) {
        aplicarDados(findById(id), dto);
    }

    private Carro buscarParaAlterarImagem(Long id) {
        return carroRepository.findByIdOptional(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Carro não encontrado."));
    }

    private void aplicarDados(Carro carro, CarroRequestDTO dto) {
        if (dto == null) throw new BadRequestException("Informe os dados do carro.");
        StatusUso status = StatusUso.valueOf(dto.StatusUsoId());
        if (status == null) throw new BadRequestException("Informe um status de uso válido.");
        Cor cor = dto.corId() == null ? null : corRepository.findById(dto.corId());
        if (cor == null) throw new BadRequestException("Cor não encontrada.");
        Marca marca = findMarca(dto.marcaId());
        Categoria categoria = findCategoria(dto.categoriaId());

        carro.setNome(dto.nome());
        carro.setStatusUso(status);
        if (dto.preco() == null || dto.preco().compareTo(BigDecimal.ZERO) <= 0
                || dto.preco().scale() > 2 || dto.preco().precision() - dto.preco().scale() > 10) {
            throw new BadRequestException("Informe um preço positivo com até duas casas decimais.");
        }
        carro.setPreco(dto.preco());
        carro.setCor(cor);
        carro.setMarca(marca);
        carro.setCategoria(categoria);

        carro.setVersao(trimToNull(dto.versao()));
        if (dto.precoAnterior() != null) {
            if (dto.precoAnterior().compareTo(dto.preco()) <= 0
                    || dto.precoAnterior().scale() > 2
                    || dto.precoAnterior().precision() - dto.precoAnterior().scale() > 10) {
                throw new BadRequestException("O preço anterior deve ser maior que o preço atual.");
            }
            carro.setPrecoAnterior(dto.precoAnterior());
        } else {
            carro.setPrecoAnterior(null);
        }

        carro.setCambio(dto.cambio());
        carro.setCombustivel(dto.combustivel());
        if (dto.anoFabricacao() != null && dto.anoModelo() != null && dto.anoModelo() < dto.anoFabricacao()) {
            throw new BadRequestException("O ano do modelo não pode ser menor que o ano de fabricação.");
        }
        carro.setAnoFabricacao(dto.anoFabricacao());
        carro.setAnoModelo(dto.anoModelo());
        carro.setQuilometragem(dto.quilometragem());
        carro.setPortas(dto.portas());
        carro.setConsumoMedioKmL(dto.consumoMedioKmL());
        carro.setGarantia(trimToNull(dto.garantia()));
        carro.setDescricao(trimToNull(dto.descricao()));

        if (dto.opcionaisIds() != null) {
            Set<Opcional> opcionais = new LinkedHashSet<>();
            for (Long opcionalId : dto.opcionaisIds()) {
                Opcional opcional = opcionalId == null ? null : opcionalRepository.findById(opcionalId);
                if (opcional == null) {
                    throw new BadRequestException("Opcional não encontrado.");
                }
                opcionais.add(opcional);
            }
            carro.setOpcionais(opcionais);
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Marca findMarca(Long marcaId) {
        Marca marca = marcaId == null ? null : marcaRepository.findById(marcaId);
        if (marca == null) {
            throw new jakarta.ws.rs.BadRequestException("Marca não encontrada.");
        }
        return marca;
    }

    private Categoria findCategoria(Long categoriaId) {
        Categoria categoria = categoriaId == null ? null : categoriaRepository.findById(categoriaId);
        if (categoria == null) {
            throw new jakarta.ws.rs.BadRequestException("Categoria não encontrada.");
        }
        return categoria;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Carro carro = carroRepository.findByIdOptional(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new NotFoundException("Carro não encontrado."));
        if (carro.getStatusVenda() != br.unitins.model.StatusVenda.DISPONIVEL) {
            throw new jakarta.ws.rs.WebApplicationException(
                    "Não é possível excluir um carro reservado ou vendido.",
                    jakarta.ws.rs.core.Response.Status.CONFLICT);
        }
        if (vagaRepository.count("carro.id", id) > 0) {
            throw new jakarta.ws.rs.WebApplicationException(
                    "Remova o carro da vaga antes de excluí-lo.",
                    jakarta.ws.rs.core.Response.Status.CONFLICT);
        }
        if (compraRepository.count("carro.id", id) > 0) {
            throw new jakarta.ws.rs.WebApplicationException(
                    "Não é possível excluir um carro com histórico de compras.",
                    jakarta.ws.rs.core.Response.Status.CONFLICT);
        }
        CarroImagem imagem = carroImagemRepository.find("carro.id", id).firstResult();
        if (imagem != null) {
            objectStorageService.deleteObject(imagem.getObjectKey());
            carroImagemRepository.delete(imagem);
        }
        carro.getOpcionais().clear();
        carroRepository.delete(carro);

    }

}
