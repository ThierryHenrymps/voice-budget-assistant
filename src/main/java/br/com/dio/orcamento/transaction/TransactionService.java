package br.com.dio.orcamento.transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio das transações.
 *
 * Tanto os endpoints REST quanto as tools da IA passam por aqui, então
 * a IA nunca consegue salvar algo que a API normal recusaria.
 */
@Service
public class TransactionService {

    static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");
    static final int MAX_DAYS_IN_THE_PAST = 366;
    static final int MAX_PERIOD_DAYS = 366;

    private final TransactionRepository repository;
    private final Clock clock;

    public TransactionService(TransactionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public TransactionResponse create(CreateTransactionRequest request) {
        String description = requireText(request.description(), "descrição", 120);
        String category = normalizeCategory(requireText(request.category(), "categoria", 40));
        BigDecimal amount = validateAmount(request.amount());
        if (request.type() == null) {
            throw new InvalidTransactionException("Informe se é uma entrada (INCOME) ou um gasto (EXPENSE).");
        }
        LocalDate date = validateDate(request.date());

        Transaction saved = repository.save(new Transaction(
                description, amount, request.type(), category, date, Instant.now(clock)));
        return TransactionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(LocalDate start, LocalDate end) {
        Period period = resolvePeriod(start, end);
        return repository.findByDateBetweenOrderByDateDescIdDesc(period.start(), period.end())
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BalanceSummary balance(LocalDate start, LocalDate end) {
        Period period = resolvePeriod(start, end);
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Transaction t : repository.findByDateBetweenOrderByDateDescIdDesc(period.start(), period.end())) {
            if (t.getType() == TransactionType.INCOME) {
                income = income.add(t.getAmount());
            } else {
                expense = expense.add(t.getAmount());
            }
        }
        return new BalanceSummary(period.start(), period.end(), income, expense, income.subtract(expense));
    }

    /** Melhoria implementada: gastos agrupados por categoria. */
    @Transactional(readOnly = true)
    public List<CategorySummary> expensesByCategory(LocalDate start, LocalDate end) {
        Period period = resolvePeriod(start, end);
        return repository.sumExpensesByCategory(period.start(), period.end());
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NoSuchElementException("Transação " + id + " não encontrada.");
        }
        repository.deleteById(id);
    }

    // ---------------------------------------------------------------- validações

    private String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidTransactionException("A " + field + " é obrigatória.");
        }
        String trimmed = value.strip();
        if (trimmed.length() > maxLength) {
            throw new InvalidTransactionException("A " + field + " pode ter no máximo " + maxLength + " caracteres.");
        }
        return trimmed;
    }

    private BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidTransactionException("O valor precisa ser maior que zero.");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidTransactionException("O valor máximo por transação é R$ 1.000.000,00.");
        }
        if (amount.scale() > 2 && amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidTransactionException("O valor pode ter no máximo 2 casas decimais.");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private LocalDate validateDate(LocalDate date) {
        LocalDate today = LocalDate.now(clock);
        if (date == null) {
            return today;
        }
        if (date.isAfter(today)) {
            throw new InvalidTransactionException("A data não pode estar no futuro.");
        }
        if (date.isBefore(today.minusDays(MAX_DAYS_IN_THE_PAST))) {
            throw new InvalidTransactionException("Só aceitamos transações de até um ano atrás.");
        }
        return date;
    }

    /** Sem datas, o período padrão é o mês atual. */
    private Period resolvePeriod(LocalDate start, LocalDate end) {
        LocalDate today = LocalDate.now(clock);
        LocalDate s = start != null ? start : today.withDayOfMonth(1);
        LocalDate e = end != null ? end : today;
        if (s.isAfter(e)) {
            throw new InvalidTransactionException("A data inicial não pode ser depois da data final.");
        }
        if (s.plusDays(MAX_PERIOD_DAYS).isBefore(e)) {
            throw new InvalidTransactionException("O período máximo de consulta é de um ano.");
        }
        return new Period(s, e);
    }

    /**
     * "Mercado", "mercado " e "MERCADO" viram a mesma categoria: "mercado".
     * Acentos são mantidos, só a caixa e os espaços são padronizados.
     */
    static String normalizeCategory(String category) {
        String normalized = Normalizer.normalize(category, Normalizer.Form.NFC);
        return normalized.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private record Period(LocalDate start, LocalDate end) {
    }
}
