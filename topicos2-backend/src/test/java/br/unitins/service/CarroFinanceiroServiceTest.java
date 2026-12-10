package br.unitins.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Year;

import org.junit.jupiter.api.Test;

import br.unitins.dto.EstimativaCustosResponseDTO;
import br.unitins.dto.SimulacaoFinanciamentoResponseDTO;
import br.unitins.model.Carro;
import br.unitins.model.Categoria;
import br.unitins.model.Estado;
import br.unitins.model.TipoCombustivel;
import br.unitins.repository.EstadoRepository;
import jakarta.ws.rs.BadRequestException;

class CarroFinanceiroServiceTest {

    private Carro criarCarro(BigDecimal preco, String categoriaNome, Integer anoFabricacao, TipoCombustivel combustivel, BigDecimal consumo) {
        Categoria categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNome(categoriaNome);

        Carro carro = new Carro();
        carro.setId(10L);
        carro.setNome("Corolla");
        carro.setPreco(preco);
        carro.setCategoria(categoria);
        carro.setAnoFabricacao(anoFabricacao);
        carro.setCombustivel(combustivel);
        carro.setConsumoMedioKmL(consumo);
        return carro;
    }

    private Estado criarEstado(Long id, String nome, String sigla, String aliquota, int anosIsencao, boolean isentoEletrico, String licenciamento) {
        Estado estado = new Estado();
        estado.setId(id);
        estado.setNome(nome);
        estado.setSigla(sigla);
        estado.setAliquotaIpva(new BigDecimal(aliquota));
        estado.setAnosIsencaoIpva(anosIsencao);
        estado.setIsentoEletrico(isentoEletrico);
        estado.setTaxaLicenciamento(new BigDecimal(licenciamento));
        return estado;
    }

    private CarroFinanceiroService criarService(Carro carro, Estado estado) {
        CarroFinanceiroService service = new CarroFinanceiroService();
        service.carroService = new CarroServiceImpl() {
            @Override
            public Carro findById(Long id) {
                return carro;
            }
        };
        service.estadoRepository = new EstadoRepository() {
            @Override
            public Estado findById(Long id) {
                return estado;
            }

            @Override
            public Estado findBySigla(String sigla) {
                return estado;
            }
        };
        return service;
    }

    @Test
    void calculaIpvaECustoMensalParaEstadoPadrao() {
        Carro carro = criarCarro(new BigDecimal("100000.00"), "Sedan", Year.now().getValue() - 1, TipoCombustivel.FLEX, new BigDecimal("10.00"));
        Estado to = criarEstado(1L, "Tocantins", "TO", "2.00", 15, false, "120.00");
        CarroFinanceiroService service = criarService(carro, to);

        EstimativaCustosResponseDTO custos = service.calcularCustos(10L, 1L, 1000, new BigDecimal("6.00"));

        assertFalse(custos.isentoIpva());
        assertEquals(new BigDecimal("2000.00"), custos.ipvaAnual());
        assertEquals(new BigDecimal("1800.00"), custos.ipvaAVistaComDesconto());
        assertEquals(new BigDecimal("666.67"), custos.ipvaParcelado3x());
        assertEquals(new BigDecimal("200.00"), custos.ipvaParcelado10x());
        assertEquals(new BigDecimal("120.00"), custos.taxaLicenciamento());
        assertEquals(new BigDecimal("600.00"), custos.combustivelMensalEstimado());
        assertTrue(custos.custoMensalTotalEstimado().compareTo(new BigDecimal("1000.00")) > 0);
    }

    @Test
    void aplicaIsencaoIpvaPorIdadeEEletrico() {
        Carro antigo = criarCarro(new BigDecimal("40000.00"), "Hatch", Year.now().getValue() - 16, TipoCombustivel.FLEX, new BigDecimal("12.00"));
        Estado to = criarEstado(1L, "Tocantins", "TO", "2.00", 15, false, "110.00");
        EstimativaCustosResponseDTO custosAntigo = criarService(antigo, to).calcularCustos(10L, 1L, 800, null);

        assertTrue(custosAntigo.isentoIpva());
        assertEquals(new BigDecimal("0.00"), custosAntigo.ipvaAnual());
        assertNotNull(custosAntigo.motivoIsencao());

        Carro eletrico = criarCarro(new BigDecimal("150000.00"), "SUV", Year.now().getValue(), TipoCombustivel.ELETRICO, new BigDecimal("6.50"));
        Estado df = criarEstado(3L, "Distrito Federal", "DF", "3.50", 15, true, "120.00");
        EstimativaCustosResponseDTO custosEletrico = criarService(eletrico, df).calcularCustos(10L, 3L, 800, null);

        assertTrue(custosEletrico.isentoIpva());
        assertEquals(new BigDecimal("0.00"), custosEletrico.ipvaAnual());
    }

    @Test
    void simulaFinanciamentoPriceESac() {
        Carro carro = criarCarro(new BigDecimal("100000.00"), "Sedan", 2025, TipoCombustivel.FLEX, new BigDecimal("12.00"));
        Estado to = criarEstado(1L, "Tocantins", "TO", "2.00", 15, false, "110.00");
        CarroFinanceiroService service = criarService(carro, to);

        SimulacaoFinanciamentoResponseDTO price = service.simularFinanciamento(
                10L, new BigDecimal("20000.00"), 48, new BigDecimal("1.50"), "PRICE");
        assertEquals("PRICE", price.sistema());
        assertEquals(new BigDecimal("80000.00"), price.valorFinanciado());
        assertEquals(price.primeiraParcela(), price.ultimaParcela());
        assertTrue(price.totalJuros().compareTo(BigDecimal.ZERO) > 0);

        SimulacaoFinanciamentoResponseDTO sac = service.simularFinanciamento(
                10L, new BigDecimal("20000.00"), 48, new BigDecimal("1.50"), "SAC");
        assertEquals("SAC", sac.sistema());
        assertTrue(sac.primeiraParcela().compareTo(sac.ultimaParcela()) > 0);
        assertTrue(sac.totalJuros().compareTo(price.totalJuros()) < 0);

        assertThrows(BadRequestException.class, () ->
                service.simularFinanciamento(10L, new BigDecimal("100000.00"), 48, new BigDecimal("1.50"), "PRICE"));
        assertThrows(BadRequestException.class, () ->
                service.simularFinanciamento(10L, new BigDecimal("10000.00"), 48, new BigDecimal("1.50"), "INVALIDO"));
    }
}
