package sprinboot.thabatfinancesystem.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sprinboot.thabatfinancesystem.API.ApiException;
import sprinboot.thabatfinancesystem.DTO.ExpenseBudgetDTO;
import sprinboot.thabatfinancesystem.DTO.DailyLimitDTO;
import sprinboot.thabatfinancesystem.DTO.MostBudgetUsedDTO;
import sprinboot.thabatfinancesystem.Model.ExpenseBudget;
import sprinboot.thabatfinancesystem.Model.ExpenseTransaction;
import sprinboot.thabatfinancesystem.Model.User;
import sprinboot.thabatfinancesystem.Repository.ExpenseBudgetRepository;
import sprinboot.thabatfinancesystem.Repository.UserRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenseBudgetService {

    private final ExpenseBudgetRepository expenseBudgetRepository;
    private final ExpenseTransactionService expenseTransactionService;
    private final UserService userService;
    private final UserRepository userRepository;

    /* CRUD */

    public List<ExpenseBudget> getAllExpenseBudget() {
        return expenseBudgetRepository.findAll();
    }

    public List<ExpenseBudget> getExpenseBudgetByUserId(Integer userId) {
        return expenseBudgetRepository.findAllByUserId(userId);
    }

    public ExpenseBudget getExpenseBudgetById(Integer id) {
        return expenseBudgetRepository.findById(id)
                .orElseThrow(() -> new ApiException("Cannot find expense budget with the selected ID"));
    }

    public ExpenseBudgetDTO getExpenseBudgetByIdDTO(Integer id) {
        ExpenseBudget budget = expenseBudgetRepository.findById(id)
                .orElseThrow(() -> new ApiException("Cannot find expense budget with the selected ID"));
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = LocalDate.now();

        Double spentThisMonth = expenseBudgetRepository.sumExpensesForBudgetInRange(budget.getId(),start, end);

        return new ExpenseBudgetDTO(
                budget.getId(),
                budget.getTitle(),
                budget.getTotalLimit(),
                spentThisMonth,
                budget.getPercentegeToNotify()
        );
    }

    public String addExpenseBudget(ExpenseBudget expenseBudget) {

        userRepository.findById(expenseBudget.getUserId()).orElseThrow(() ->
                new ApiException("Cannot find user with ID " + expenseBudget.getUserId()));

        if (expenseBudgetRepository.existsByUserIdAndTitle(expenseBudget.getUserId(), expenseBudget.getTitle())) {
            throw new ApiException("ExpenseBudget with this title already exists for the user");
        }


        expenseBudgetRepository.save(expenseBudget);
        String note = checkIfBudgetsExceedBalance(expenseBudget.getUserId());
        return note.startsWith("Note") ? note : "";
    }

    public void updateExpenseBudget(Integer id, ExpenseBudget expenseBudget) {
        ExpenseBudget oldExpenseBudget = expenseBudgetRepository.findById(id).orElseThrow(() ->
                new ApiException("Cannot find budget with the selected ID"));


        oldExpenseBudget.setTitle(expenseBudget.getTitle());
        oldExpenseBudget.setTotalLimit(expenseBudget.getTotalLimit());
        oldExpenseBudget.setCurrentSpending(expenseBudget.getCurrentSpending());
        oldExpenseBudget.setPercentegeToNotify(expenseBudget.getPercentegeToNotify());

        expenseBudgetRepository.save(oldExpenseBudget);
    }

    public void deleteExpenseBudget(Integer id) {
        ExpenseBudget expenseBudget = expenseBudgetRepository.findById(id).orElseThrow(() ->
                new ApiException("Cannot find budget with the selected ID"));
        expenseBudgetRepository.delete(expenseBudget);
    }


    public String getExpenseBudgetStatus(Integer expenseBudgetId) {
        ExpenseBudget b = getExpenseBudgetById(expenseBudgetId);

        LocalDate today = LocalDate.now();

        LocalDate startOfMonth = today.withDayOfMonth(1);
        LocalDate endOfMonth = today.withDayOfMonth(today.lengthOfMonth());

        double spentThisMonth = expenseTransactionService
                .getTransactionsByBudgetAndDateRange(expenseBudgetId, startOfMonth, endOfMonth)
                .stream()
                .mapToDouble(ExpenseTransaction::getAmount)
                .sum();

        if (spentThisMonth >= b.getTotalLimit()) {
            return "Selected expense budget exceeded the total limit";
        }
        double percent = b.getTotalLimit() > 0 ? (spentThisMonth / b.getTotalLimit()) * 100.0 : 0.0;
        return String.format("Spent this month: %.2f (%.2f%% of limit).", spentThisMonth, percent);
    }


    public DailyLimitDTO getAllowedDailyLimit(Integer expenseBudgetId) {
        ExpenseBudget expenseBudget = getExpenseBudgetById(expenseBudgetId);

        LocalDate today = LocalDate.now();
        LocalDate startOfMonth = today.withDayOfMonth(1);
        LocalDate endOfMonth = today.withDayOfMonth(today.lengthOfMonth());

        double spentThisMonth = expenseTransactionService
                .getTransactionsByBudgetAndDateRange(expenseBudgetId, startOfMonth, endOfMonth)
                .stream()
                .mapToDouble(ExpenseTransaction::getAmount)
                .sum();

        long daysLeft = ChronoUnit.DAYS.between(today, endOfMonth) + 1;
        double remainingAmount = expenseBudget.getTotalLimit() - spentThisMonth;
        double allowedDaily = (remainingAmount > 0 && daysLeft > 0) ? (remainingAmount / daysLeft) : 0.0;

        return new DailyLimitDTO(
                expenseBudget.getTitle(),
                expenseBudget.getTotalLimit(),
                String.format("%.2f", spentThisMonth),
                String.format("%.2f", remainingAmount),
                daysLeft,
                String.format("%.2f", allowedDaily)
        );
    }

    public MostBudgetUsedDTO mostUsedThisMonth(Integer userId) {
        List<ExpenseBudget> budgets = getExpenseBudgetByUserId(userId);
        if (budgets.isEmpty()) throw new ApiException("User has no expense budgets");

        ExpenseBudget top = budgets.stream()
                .max(Comparator.comparingDouble(b ->
                        expenseTransactionService.getTotalExpenseForBudgetThisMonth(b.getUserId())))
                .orElseThrow(() -> new ApiException("No expenses this month"));
        double spent = expenseTransactionService.getTotalExpenseForBudgetThisMonth(top.getId());
        double target = top.getTotalLimit() != null ? top.getTotalLimit() : 0.0;
        double percent = target > 0 ? (spent / target) * 100.0 : 0.0;

        return new MostBudgetUsedDTO(
                top.getId(),
                top.getTitle(),
                spent,
                target,
                Double.parseDouble(String.format("%.2f", percent))
        );
    }


    public List<ExpenseBudget> withNoTransactionThisMonth(Integer userId) {
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = LocalDate.now();

        List<ExpenseBudget> result = getExpenseBudgetByUserId(userId).stream().filter(b ->
                expenseTransactionService.getTransactionsByBudgetAndDateRange(b.getId(), start, end).isEmpty()
        ).toList();

        if (result.isEmpty()) throw new ApiException("Cannot find expense budgets with no transactions");
        return result;
    }


    public String checkIfBudgetsExceedBalance(Integer userId) {
        List<ExpenseBudget> budgets = getExpenseBudgetByUserId(userId);
        User user = userService.getUserById(userId);

        double sumLimits = budgets.stream().mapToDouble(ExpenseBudget::getTotalLimit).sum();

        if (sumLimits > user.getBalance()) return "Note: total expense budgets exceed user's balance";
        return "The budgets are within the user's balance";
    }
}
