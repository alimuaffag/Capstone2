package sprinboot.thabatfinancesystem.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sprinboot.thabatfinancesystem.API.ApiException;
import sprinboot.thabatfinancesystem.Model.ExpenseBudget;
import sprinboot.thabatfinancesystem.Model.ExpenseTransaction;
import sprinboot.thabatfinancesystem.Model.User;
import sprinboot.thabatfinancesystem.Repository.ExpenseBudgetRepository;
import sprinboot.thabatfinancesystem.Repository.ExpenseTransactionRepository;

import sprinboot.thabatfinancesystem.Repository.UserRepository;


import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenseTransactionService {


    private final ExpenseTransactionRepository expenseTransactionRepository;
    private final UserRepository userRepository;
    private final ExpenseBudgetRepository expenseBudgetRepository;


    public List<ExpenseTransaction> getAllTransaction() {
        return expenseTransactionRepository.findAll();
    }

    public void addNewTransaction(ExpenseTransaction transaction) {

        ExpenseBudget budget = validateTransactionAndGetBudget(transaction);
        double current = budget.getCurrentSpending() != 0 ? budget.getCurrentSpending() : 0.0;
        budget.setCurrentSpending(current + transaction.getAmount());


        expenseTransactionRepository.save(transaction);
        expenseBudgetRepository.save(budget);
    }

    public void updateTransaction(Integer transactionId, ExpenseTransaction transaction) {

        ExpenseTransaction oldTransaction = expenseTransactionRepository.findTransactionById(transactionId);
        if (oldTransaction == null) throw new ApiException("Cannot find transaction with selected ID");

        ExpenseBudget budget = validateTransactionAndGetBudget(transaction);
        budget.setCurrentSpending(transaction.getAmount() + budget.getCurrentSpending());
        oldTransaction.setAmount(transaction.getAmount());

        expenseTransactionRepository.save(transaction);
        expenseBudgetRepository.save(budget);
    }

    public void deleteTransaction(Integer transactionId) {

        ExpenseTransaction transaction = expenseTransactionRepository.findTransactionById(transactionId);
        if (transaction == null) throw new ApiException("Cannot find transaction with selected ID");

        expenseTransactionRepository.delete(transaction);
    }


    public String getMonthlyExpense(Integer userId) {

        String message = "Total expense amount for this month is: ";
        Double total =getTotalExpenseForBudgetThisMonth(userId);
        return total != null ? message + total : message + 0.0;
    }


    public ExpenseBudget validateTransactionAndGetBudget(ExpenseTransaction transaction) {

        User user = userRepository.findUsersById(transaction.getUserId());
        if (user == null) throw new ApiException("Cannot find user with selected ID");

        // TODO check if budget belong the user
        ExpenseBudget budget = expenseBudgetRepository.findBudgetsById(transaction.getBudgetId());
        if (budget == null) throw new ApiException("Cannot find budget with selected ID");


        return budget;
    }


    public List<ExpenseTransaction> getAllByBudgetIdBetween(Integer budgetId) {
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = LocalDate.now();
        return expenseTransactionRepository.getCategoryExpensesThisMonth(budgetId, start, end);
    }

    public List<ExpenseTransaction> getTransactionsByUserId(Integer userId) {
        return expenseTransactionRepository.findTransactionsByUserId(userId);
    }

    public List<ExpenseTransaction> getTransactionsByBudgetAndDateRange(Integer budgetId, LocalDate start, LocalDate end) {
        return expenseTransactionRepository.findByBudgetIdAndCreatedDateBetween(
                budgetId, start, end
        );
    }

    public Double getTotalExpenseForBudgetThisMonth(Integer userId) {
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth());

        return expenseTransactionRepository.getTotalAmountByTypeThisMonth(userId,start,end);
    }

}
