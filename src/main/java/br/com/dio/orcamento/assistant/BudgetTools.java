package br.com.dio.orcamento.assistant;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import br.com.dio.orcamento.transaction.BalanceSummary;
import br.com.dio.orcamento.transaction.CategorySummary;
import br.com.dio.orcamento.transaction.CreateTransactionRequest;
import br.com.dio.orcamento.transaction.TransactionResponse;
import br.com.dio.orcamento.transaction.TransactionService;
import br.com.dio.orcamento.transaction.TransactionType;

/**
 * Funções reais da aplicação que a IA pode chamar (Tool Calling).
 *
 * A IA só decide QUAL função chamar e com quais argumentos. Quem executa
 * é o nosso código, passando pelas mesmas validações do TransactionService.
 * As descrições abaixo são lidas pelo modelo: elas são parte do "prompt".
 */
@Component
public class BudgetTools {

    private final TransactionService transactionService;

    public BudgetTools(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @Tool(description = """
            Registra uma nova transação financeira. Use quando a pessoa disser que gastou,
            pagou, comprou, recebeu ou ganhou dinheiro.""")
    public TransactionResponse registerTransaction(
            @ToolParam(description = "Descrição curta, por exemplo 'Almoço no restaurante'") String description,
            @ToolParam(description = "Valor positivo em reais, com ponto como separador decimal, por exemplo 35.90") BigDecimal amount,
            @ToolParam(description = "EXPENSE para gasto/saída de dinheiro, INCOME para entrada de dinheiro") TransactionType type,
            @ToolParam(description = "Categoria em uma ou duas palavras, por exemplo alimentação, transporte, moradia, salário, lazer") String category,
            @ToolParam(description = "Data da transação no formato AAAA-MM-DD. Omita se for hoje.", required = false) LocalDate date) {
        return transactionService.create(new CreateTransactionRequest(description, amount, type, category, date));
    }

    @Tool(description = "Lista as transações de um período. Sem datas, usa o mês atual.")
    public List<TransactionResponse> listTransactions(
            @ToolParam(description = "Data inicial AAAA-MM-DD", required = false) LocalDate start,
            @ToolParam(description = "Data final AAAA-MM-DD", required = false) LocalDate end) {
        return transactionService.list(start, end);
    }

    @Tool(description = "Calcula o total de entradas, o total de gastos e o saldo de um período. Sem datas, usa o mês atual.")
    public BalanceSummary getBalance(
            @ToolParam(description = "Data inicial AAAA-MM-DD", required = false) LocalDate start,
            @ToolParam(description = "Data final AAAA-MM-DD", required = false) LocalDate end) {
        return transactionService.balance(start, end);
    }

    @Tool(description = """
            Soma os gastos por categoria num período, do maior para o menor. Use para perguntas como
            'onde eu mais gastei?' ou 'quanto gastei com transporte?'. Sem datas, usa o mês atual.""")
    public List<CategorySummary> getExpensesByCategory(
            @ToolParam(description = "Data inicial AAAA-MM-DD", required = false) LocalDate start,
            @ToolParam(description = "Data final AAAA-MM-DD", required = false) LocalDate end) {
        return transactionService.expensesByCategory(start, end);
    }
}
