package br.com.dio.orcamento.transaction;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByDateBetweenOrderByDateDescIdDesc(LocalDate start, LocalDate end);

    /** Soma dos gastos por categoria, do maior para o menor. */
    @Query("""
            select new br.com.dio.orcamento.transaction.CategorySummary(t.category, sum(t.amount), count(t))
            from Transaction t
            where t.type = br.com.dio.orcamento.transaction.TransactionType.EXPENSE
              and t.date between :start and :end
            group by t.category
            order by sum(t.amount) desc
            """)
    List<CategorySummary> sumExpensesByCategory(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
