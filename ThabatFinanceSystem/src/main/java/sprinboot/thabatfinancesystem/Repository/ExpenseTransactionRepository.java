package sprinboot.thabatfinancesystem.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sprinboot.thabatfinancesystem.Model.ExpenseTransaction;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseTransactionRepository extends JpaRepository<ExpenseTransaction, Integer> {

    ExpenseTransaction findTransactionById(Integer id);


    @Query("SELECT t FROM ExpenseTransaction t " +
            "WHERE t.budgetId = :budgetId " +
            "AND t.createdDate BETWEEN :start AND :end ")
    List<ExpenseTransaction> getCategoryExpensesThisMonth(Integer budgetId, LocalDate start, LocalDate end);

    @Query("SELECT SUM(t.amount) FROM ExpenseTransaction t " +
            "WHERE t.userId =:userId AND " +
            "t.createdDate BETWEEN :start And :end")
    Double getTotalAmountByTypeThisMonth(Integer userId,  LocalDate start, LocalDate end);

    List<ExpenseTransaction> findByBudgetIdAndCreatedDateBetween(
            Integer budgetId, LocalDate start, LocalDate end
    );

    List<ExpenseTransaction> findTransactionsByUserId(Integer userId);
}
