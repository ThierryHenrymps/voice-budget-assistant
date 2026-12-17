package br.com.dio.orcamento.transaction;

import static br.com.dio.orcamento.FixedClockConfig.TODAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import br.com.dio.orcamento.FixedClockConfig;

@DataJpaTest
@Import({TransactionService.class, FixedClockConfig.class})
class TransactionServiceTest {

    @Autowired
    TransactionService service;

    private TransactionResponse expense(String description, String amount, String category, LocalDate date) {
        return service.create(new CreateTransactionRequest(description, new BigDecimal(amount),
                TransactionType.EXPENSE, category, date));
    }

    @Test
    void createsWithTodayWhenDateIsMissingAndNormalizesCategory() {
        TransactionResponse created = expense("  Almoço  ", "35.9", "  ALIMENTAÇÃO ", null);

        assertThat(created.id()).isNotNull();
        assertThat(created.description()).isEqualTo("Almoço");
        assertThat(created.amount()).isEqualByComparingTo("35.90");
        assertThat(created.category()).isEqualTo("alimentação");
        assertThat(created.date()).isEqualTo(TODAY);
    }

    @Test
    void rejectsZeroOrNegativeAmount() {
        assertThatThrownBy(() -> expense("Café", "0", "alimentação", null))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("maior que zero");
        assertThatThrownBy(() -> expense("Café", "-5", "alimentação", null))
                .isInstanceOf(InvalidTransactionException.class);
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        assertThatThrownBy(() -> expense("Café", "5.999", "alimentação", null))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("2 casas decimais");
    }

    @Test
    void acceptsTrailingZerosBeyondTwoDecimals() {
        assertThat(expense("Café", "5.500", "alimentação", null).amount()).isEqualByComparingTo("5.50");
    }

    @Test
    void rejectsFutureDate() {
        assertThatThrownBy(() -> expense("Show", "100", "lazer", TODAY.plusDays(1)))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("futuro");
    }

    @Test
    void rejectsDateOlderThanOneYear() {
        assertThatThrownBy(() -> expense("Show", "100", "lazer", TODAY.minusYears(2)))
                .isInstanceOf(InvalidTransactionException.class);
    }

    @Test
    void rejectsBlankDescriptionAndMissingType() {
        assertThatThrownBy(() -> expense("   ", "10", "lazer", null))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("descrição");
        assertThatThrownBy(() -> service.create(new CreateTransactionRequest("Pix", BigDecimal.TEN, null, "outros", null)))
                .isInstanceOf(InvalidTransactionException.class);
    }

    @Test
    void balanceUsesCurrentMonthByDefault() {
        service.create(new CreateTransactionRequest("Salário", new BigDecimal("3000"), TransactionType.INCOME, "salário", TODAY.withDayOfMonth(5)));
        expense("Aluguel", "1200", "moradia", TODAY.withDayOfMonth(10));
        expense("Mês passado", "999", "outros", TODAY.minusMonths(1)); // fora do período

        BalanceSummary balance = service.balance(null, null);

        assertThat(balance.start()).isEqualTo(TODAY.withDayOfMonth(1));
        assertThat(balance.totalIncome()).isEqualByComparingTo("3000");
        assertThat(balance.totalExpense()).isEqualByComparingTo("1200");
        assertThat(balance.balance()).isEqualByComparingTo("1800");
    }

    @Test
    void groupsExpensesByCategoryFromHighestToLowest() {
        expense("Uber", "20", "transporte", TODAY);
        expense("Mercado", "150", "alimentação", TODAY);
        expense("Ônibus", "5", "Transporte", TODAY); // mesma categoria após normalizar
        service.create(new CreateTransactionRequest("Salário", new BigDecimal("3000"), TransactionType.INCOME, "salário", TODAY));

        List<CategorySummary> summary = service.expensesByCategory(null, null);

        assertThat(summary).extracting(CategorySummary::category).containsExactly("alimentação", "transporte");
        assertThat(summary.get(1).total()).isEqualByComparingTo("25");
        assertThat(summary.get(1).count()).isEqualTo(2);
    }

    @Test
    void rejectsInvertedPeriod() {
        assertThatThrownBy(() -> service.list(TODAY, TODAY.minusDays(1)))
                .isInstanceOf(InvalidTransactionException.class);
    }
}
