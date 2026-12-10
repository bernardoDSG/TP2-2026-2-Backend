package br.unitins.dto;

import java.math.BigDecimal;

public record SimulacaoFinanciamentoResponseDTO(
    Long carroId,
    String sistema,
    BigDecimal valorVeiculo,
    BigDecimal valorEntrada,
    BigDecimal percentualEntrada,
    BigDecimal valorFinanciado,
    Integer parcelas,
    BigDecimal taxaJurosMensal,
    BigDecimal primeiraParcela,
    BigDecimal ultimaParcela,
    BigDecimal totalParcelas,
    BigDecimal totalJuros,
    BigDecimal totalGeral
) {}
