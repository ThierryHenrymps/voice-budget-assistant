package br.com.dio.orcamento.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BalanceSummary(LocalDate start, LocalDate end,
                             BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal balance) {
}
