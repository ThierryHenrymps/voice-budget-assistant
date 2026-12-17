package br.com.dio.orcamento.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados para criar uma transação. As anotações validam a entrada REST;
 * o TransactionService repete as regras para que a IA (Tool Calling)
 * também passe por elas.
 *
 * @param date opcional: se vier nulo, usamos a data de hoje
 */
public record CreateTransactionRequest(
        @NotBlank @Size(max = 120) String description,
        @NotNull @DecimalMin(value = "0.01") @DecimalMax(value = "1000000.00") @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull TransactionType type,
        @NotBlank @Size(max = 40) String category,
        LocalDate date) {
}
