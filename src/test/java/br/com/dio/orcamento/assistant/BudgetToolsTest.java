package br.com.dio.orcamento.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

import br.com.dio.orcamento.transaction.TransactionService;

/**
 * Mostra o que o modelo realmente "enxerga": o nome, a descrição e o
 * JSON Schema dos parâmetros de cada tool, gerados a partir das anotações.
 */
class BudgetToolsTest {

    private final ToolCallback[] callbacks = ToolCallbacks.from(new BudgetTools(mock(TransactionService.class)));

    @Test
    void exposesTheFourTools() {
        assertThat(Arrays.stream(callbacks).map(c -> c.getToolDefinition().name()))
                .containsExactlyInAnyOrder("registerTransaction", "listTransactions", "getBalance", "getExpensesByCategory");
    }

    @Test
    void registerTransactionSchemaRequiresAmountAndTypeButNotDate() {
        String schema = Arrays.stream(callbacks)
                .filter(c -> c.getToolDefinition().name().equals("registerTransaction"))
                .findFirst().orElseThrow()
                .getToolDefinition().inputSchema();

        assertThat(schema).contains("\"amount\"", "\"EXPENSE\"", "\"INCOME\"");
        assertThat(schema).containsPattern("\"required\"\\s*:\\s*\\[[^]]*\"amount\"");
        assertThat(schema).doesNotContainPattern("\"required\"\\s*:\\s*\\[[^]]*\"date\"");
    }
}
