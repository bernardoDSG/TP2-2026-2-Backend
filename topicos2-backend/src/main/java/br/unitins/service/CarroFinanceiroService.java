package br.unitins.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Year;
import java.util.Locale;

import br.unitins.dto.EstimativaCustosResponseDTO;
import br.unitins.dto.SimulacaoFinanciamentoResponseDTO;
import br.unitins.model.Carro;
import br.unitins.model.Estado;
import br.unitins.model.TipoCombustivel;
import br.unitins.repository.EstadoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

@ApplicationScoped
public class CarroFinanceiroService {

    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal DOZE = new BigDecimal("12");
    private static final BigDecimal TRES = new BigDecimal("3");
    private static final BigDecimal DEZ = new BigDecimal("10");
    private static final BigDecimal DESCONTO_AVISTA_FATOR = new BigDecimal("0.90");
    private static final BigDecimal CONSUMO_PADRAO_KML = new BigDecimal("12.00");
    private static final BigDecimal PRECO_COMBUSTIVEL_PADRAO = new BigDecimal("6.19");
    private static final BigDecimal TAXA_FINANCIAMENTO_PADRAO = new BigDecimal("1.49");
    private static final BigDecimal PERCENTUAL_ENTRADA_PADRAO = new BigDecimal("0.20");
    private static final MathContext MC = new MathContext(12, RoundingMode.HALF_UP);

    @Inject
    CarroService carroService;

    @Inject
    EstadoRepository estadoRepository;

    public EstimativaCustosResponseDTO calcularCustos(
            Long carroId,
            Long estadoId,
            Integer kmMesParam,
            BigDecimal precoCombustivelParam) {
        Carro carro = carroService.findById(carroId);
        Estado estado = resolverEstado(estadoId);

        int kmMes = kmMesParam == null ? 1000 : kmMesParam;
        if (kmMes < 0 || kmMes > 20000) {
            throw new BadRequestException("Informe uma quilometragem mensal entre 0 e 20.000 km.");
        }

        BigDecimal baseCalculo = carro.getPreco().setScale(2, RoundingMode.HALF_UP);
        BigDecimal aliquota = estado.getAliquotaIpva();

        boolean isento = false;
        String motivoIsencao = null;
        if (estado.isIsentoEletrico() && carro.getCombustivel() == TipoCombustivel.ELETRICO) {
            isento = true;
            motivoIsencao = "Isenção de IPVA para veículos elétricos em " + estado.getSigla() + ".";
        } else if (carro.getAnoFabricacao() != null && estado.getAnosIsencaoIpva() != null) {
            int idade = Year.now().getValue() - carro.getAnoFabricacao();
            if (idade >= estado.getAnosIsencaoIpva()) {
                isento = true;
                motivoIsencao = String.format(
                        Locale.ROOT,
                        "Isento em %s por ter %d anos de fabricação (regra: %d+ anos).",
                        estado.getSigla(), idade, estado.getAnosIsencaoIpva());
            }
        }

        BigDecimal ipvaAnual = isento
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : baseCalculo.multiply(aliquota).divide(CEM, 2, RoundingMode.HALF_UP);

        BigDecimal ipvaAVista = ipvaAnual.multiply(DESCONTO_AVISTA_FATOR).setScale(2, RoundingMode.HALF_UP);
        BigDecimal ipva3x = ipvaAnual.divide(TRES, 2, RoundingMode.HALF_UP);
        BigDecimal ipva10x = ipvaAnual.divide(DEZ, 2, RoundingMode.HALF_UP);
        BigDecimal ipvaMensal = ipvaAnual.divide(DOZE, 2, RoundingMode.HALF_UP);

        BigDecimal licenciamento = estado.getTaxaLicenciamento().setScale(2, RoundingMode.HALF_UP);
        BigDecimal licenciamentoMensal = licenciamento.divide(DOZE, 2, RoundingMode.HALF_UP);

        BigDecimal aliquotaSeguro = aliquotaSeguroPorCategoria(carro.getCategoria().getNome());
        BigDecimal seguroAnual = baseCalculo.multiply(aliquotaSeguro).divide(CEM, 2, RoundingMode.HALF_UP);
        BigDecimal seguroMensal = seguroAnual.divide(DOZE, 2, RoundingMode.HALF_UP);

        BigDecimal consumo = carro.getConsumoMedioKmL() != null && carro.getConsumoMedioKmL().compareTo(BigDecimal.ZERO) > 0
                ? carro.getConsumoMedioKmL().setScale(2, RoundingMode.HALF_UP)
                : CONSUMO_PADRAO_KML;

        BigDecimal precoCombustivel;
        if (precoCombustivelParam != null) {
            if (precoCombustivelParam.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Informe um preço de combustível positivo.");
            }
            precoCombustivel = precoCombustivelParam.setScale(2, RoundingMode.HALF_UP);
        } else if (carro.getCombustivel() != null) {
            precoCombustivel = carro.getCombustivel().getPrecoMedioReferencia();
        } else {
            precoCombustivel = PRECO_COMBUSTIVEL_PADRAO;
        }

        BigDecimal combustivelMensal = kmMes == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(kmMes)
                        .divide(consumo, 6, RoundingMode.HALF_UP)
                        .multiply(precoCombustivel)
                        .setScale(2, RoundingMode.HALF_UP);

        BigDecimal custoMensalTotal = ipvaMensal
                .add(licenciamentoMensal)
                .add(seguroMensal)
                .add(combustivelMensal)
                .setScale(2, RoundingMode.HALF_UP);

        return new EstimativaCustosResponseDTO(
                carro.getId(),
                estado.getId(),
                estado.getNome(),
                estado.getSigla(),
                baseCalculo,
                aliquota,
                isento,
                motivoIsencao,
                ipvaAnual,
                ipvaAVista,
                ipva3x,
                ipva10x,
                ipvaMensal,
                licenciamento,
                licenciamentoMensal,
                seguroAnual,
                seguroMensal,
                kmMes,
                consumo,
                precoCombustivel,
                combustivelMensal,
                custoMensalTotal);
    }

    public SimulacaoFinanciamentoResponseDTO simularFinanciamento(
            Long carroId,
            BigDecimal entradaParam,
            Integer parcelasParam,
            BigDecimal taxaMensalParam,
            String sistemaParam) {
        Carro carro = carroService.findById(carroId);
        BigDecimal valorVeiculo = carro.getPreco().setScale(2, RoundingMode.HALF_UP);

        int parcelas = parcelasParam == null ? 48 : parcelasParam;
        if (parcelas < 1 || parcelas > 72) {
            throw new BadRequestException("O número de parcelas deve ficar entre 1 e 72.");
        }

        BigDecimal taxaMensal = taxaMensalParam == null ? TAXA_FINANCIAMENTO_PADRAO : taxaMensalParam;
        if (taxaMensal.compareTo(BigDecimal.ZERO) < 0 || taxaMensal.compareTo(new BigDecimal("15")) > 0) {
            throw new BadRequestException("A taxa de juros mensal deve ficar entre 0% e 15%.");
        }
        taxaMensal = taxaMensal.setScale(2, RoundingMode.HALF_UP);

        BigDecimal entrada = entradaParam == null
                ? valorVeiculo.multiply(PERCENTUAL_ENTRADA_PADRAO).setScale(2, RoundingMode.HALF_UP)
                : entradaParam.setScale(2, RoundingMode.HALF_UP);

        if (entrada.compareTo(BigDecimal.ZERO) < 0 || entrada.compareTo(valorVeiculo) >= 0) {
            throw new BadRequestException("A entrada deve ser maior ou igual a zero e menor que o valor do veículo.");
        }

        String sistema = sistemaParam == null || sistemaParam.isBlank()
                ? "PRICE"
                : sistemaParam.trim().toUpperCase(Locale.ROOT);
        if (!sistema.equals("PRICE") && !sistema.equals("SAC")) {
            throw new BadRequestException("Sistema de amortização inválido. Utilize PRICE ou SAC.");
        }

        BigDecimal valorFinanciado = valorVeiculo.subtract(entrada).setScale(2, RoundingMode.HALF_UP);
        BigDecimal percentualEntrada = entrada.multiply(CEM).divide(valorVeiculo, 2, RoundingMode.HALF_UP);
        BigDecimal taxaDecimal = taxaMensal.divide(CEM, MC);
        BigDecimal n = BigDecimal.valueOf(parcelas);

        BigDecimal primeiraParcela;
        BigDecimal ultimaParcela;
        BigDecimal totalParcelas;
        BigDecimal totalJuros;

        if (taxaDecimal.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal parcelaSemJuros = valorFinanciado.divide(n, 2, RoundingMode.HALF_UP);
            primeiraParcela = parcelaSemJuros;
            ultimaParcela = parcelaSemJuros;
            totalParcelas = valorFinanciado;
            totalJuros = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        } else if (sistema.equals("PRICE")) {
            BigDecimal fator = BigDecimal.ONE.add(taxaDecimal, MC).pow(parcelas, MC);
            BigDecimal numerador = taxaDecimal.multiply(fator, MC);
            BigDecimal denominador = fator.subtract(BigDecimal.ONE, MC);
            BigDecimal parcela = valorFinanciado.multiply(numerador, MC)
                    .divide(denominador, 2, RoundingMode.HALF_UP);
            primeiraParcela = parcela;
            ultimaParcela = parcela;
            totalParcelas = parcela.multiply(n).setScale(2, RoundingMode.HALF_UP);
            totalJuros = totalParcelas.subtract(valorFinanciado).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        } else {
            BigDecimal amortizacao = valorFinanciado.divide(n, MC);
            BigDecimal jurosPrimeira = valorFinanciado.multiply(taxaDecimal, MC);
            BigDecimal jurosUltima = amortizacao.multiply(taxaDecimal, MC);
            primeiraParcela = amortizacao.add(jurosPrimeira, MC).setScale(2, RoundingMode.HALF_UP);
            ultimaParcela = amortizacao.add(jurosUltima, MC).setScale(2, RoundingMode.HALF_UP);
            totalJuros = valorFinanciado
                    .multiply(taxaDecimal, MC)
                    .multiply(BigDecimal.valueOf(parcelas + 1L), MC)
                    .divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
            totalParcelas = valorFinanciado.add(totalJuros).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal totalGeral = entrada.add(totalParcelas).setScale(2, RoundingMode.HALF_UP);

        return new SimulacaoFinanciamentoResponseDTO(
                carro.getId(),
                sistema,
                valorVeiculo,
                entrada,
                percentualEntrada,
                valorFinanciado,
                parcelas,
                taxaMensal,
                primeiraParcela,
                ultimaParcela,
                totalParcelas,
                totalJuros,
                totalGeral);
    }

    private Estado resolverEstado(Long estadoId) {
        if (estadoId != null) {
            Estado estado = estadoRepository.findById(estadoId);
            if (estado == null) {
                throw new NotFoundException("Estado não encontrado.");
            }
            return estado;
        }
        Estado tocantins = estadoRepository.findBySigla("TO");
        if (tocantins != null) {
            return tocantins;
        }
        return estadoRepository.find("order by nome").firstResultOptional()
                .orElseThrow(() -> new NotFoundException("Nenhum estado cadastrado para cálculo de IPVA."));
    }

    private BigDecimal aliquotaSeguroPorCategoria(String categoriaNome) {
        if (categoriaNome == null) {
            return new BigDecimal("4.00");
        }
        String nome = categoriaNome.trim().toLowerCase(Locale.ROOT);
        if (nome.contains("suv") || nome.contains("picape")) {
            return new BigDecimal("4.50");
        }
        if (nome.contains("sedan")) {
            return new BigDecimal("4.20");
        }
        return new BigDecimal("3.80");
    }
}
