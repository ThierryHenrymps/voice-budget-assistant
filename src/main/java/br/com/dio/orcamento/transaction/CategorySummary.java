package br.com.dio.orcamento.transaction;

import java.math.BigDecimal;

/** Quanto foi gasto numa categoria e em quantas transações. */
public record CategorySummary(String category, BigDecimal total, Long count) {
}
