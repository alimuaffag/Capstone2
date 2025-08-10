package sprinboot.thabatfinancesystem.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sprinboot.thabatfinancesystem.Model.ExpenseBudget;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseBudgetRepository extends JpaRepository<ExpenseBudget, Integer> {

    ExpenseBudget findBudgetsById(Integer id);

    boolean existsByUserIdAndTitle(Integer userId, String name);

    List<ExpenseBudget> findAllByUserId(Integer userId);

    @Query("SELECT b FROM ExpenseBudget b WHERE b.userId = :userId AND b.id NOT IN (" +
            "SELECT DISTINCT t.budgetId FROM ExpenseTransaction t " +
            "WHERE t.createdDate BETWEEN :start AND :end)")
    List<ExpenseBudget> getBudgetWithNoTransaction(Integer userId, LocalDate start, LocalDate end);



    @Query("SELECT SUM(t.amount) FROM ExpenseTransaction t " +
            "WHERE t.budgetId =:budgetId AND " +
            "t.createdDate BETWEEN :start And :end")
    Double sumExpensesForBudgetInRange(Integer budgetId, LocalDate start, LocalDate end);
}
