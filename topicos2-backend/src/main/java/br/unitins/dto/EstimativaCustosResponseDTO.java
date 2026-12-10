package br.unitins.dto;

import java.math.BigDecimal;

public record EstimativaCustosResponseDTO(
    Long carroId,
    Long estadoId,
    String estadoNome,
    String estadoSigla,
    BigDecimal baseCalculo,
    BigDecimal aliquotaIpva,
    boolean isentoIpva,
    String motivoIsencao,
    BigDecimal ipvaAnual,
    BigDecimal ipvaAVistaComDesconto,
    BigDecimal ipvaParcelado3x,
    BigDecimal ipvaParcelado10x,
    BigDecimal ipvaMensalizado,
    BigDecimal taxaLicenciamento,
    BigDecimal licenciamentoMensalizado,
    BigDecimal seguroAnualEstimado,
    BigDecimal seguroMensalEstimado,
    Integer kmMes,
    BigDecimal consumoMedioKmL,
    BigDecimal precoCombustivel,
    BigDecimal combustivelMensalEstimado,
    BigDecimal custoMensalTotalEstimado
) {}
