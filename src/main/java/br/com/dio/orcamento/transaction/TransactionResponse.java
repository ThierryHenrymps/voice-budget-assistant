package br.com.dio.orcamento.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionResponse(Long id, String description, BigDecimal amount,
                                  TransactionType type, String category, LocalDate date) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(t.getId(), t.getDescription(), t.getAmount(),
                t.getType(), t.getCategory(), t.getDate());
    }
}
