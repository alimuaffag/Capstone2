package sprinboot.thabatfinancesystem.Repository;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sprinboot.thabatfinancesystem.Model.ExpenseBudget;
import sprinboot.thabatfinancesystem.Model.SavingBudget;

import java.time.LocalDate;
import java.util.List;

public interface SavingBudgetRepository extends JpaRepository<SavingBudget, Integer> {

    SavingBudget findBudgetsById(Integer id);

    boolean existsByUserIdAndGoalName(Integer userId, String name);

    List<SavingBudget> findAllByUserId(Integer userId);
}
