package br.com.dio.orcamento.transaction;

/** Regra de negócio violada ao criar ou consultar transações. */
public class InvalidTransactionException extends RuntimeException {

    public InvalidTransactionException(String message) {
        super(message);
    }
}
