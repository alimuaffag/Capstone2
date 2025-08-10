package sprinboot.thabatfinancesystem.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sprinboot.thabatfinancesystem.API.ApiException;
import sprinboot.thabatfinancesystem.Model.SavingBudget;
import sprinboot.thabatfinancesystem.Model.SavingTransaction;
import sprinboot.thabatfinancesystem.Model.User;
import sprinboot.thabatfinancesystem.Repository.SavingBudgetRepository;
import sprinboot.thabatfinancesystem.Repository.SavingTransactionRepository;
import sprinboot.thabatfinancesystem.Repository.UserRepository;


import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SavingTransactionService {



    private final SavingTransactionRepository savingTransactionRepository;
    private final UserRepository userRepository;
private final SavingBudgetRepository savingBudgetRepository;

    public List<SavingTransaction> getAllTransaction() {
        return savingTransactionRepository.findAll();
    }

    public void addNewTransaction(SavingTransaction transaction) {

        SavingBudget budget = validateTransactionAndGetBudget(transaction);
        double current = budget.getSavedAmount() != 0 ? budget.getSavedAmount() : 0.0;
        budget.setSavedAmount(current + transaction.getAmount());


        savingTransactionRepository.save(transaction);
        savingBudgetRepository.save(budget);
    }

    public void updateTransaction(Integer transactionId, SavingTransaction transaction) {

        SavingTransaction oldTransaction = savingTransactionRepository.findTransactionById(transactionId);
        if (oldTransaction == null) throw new ApiException("Cannot find transaction with selected ID");

        SavingBudget budget = validateTransactionAndGetBudget(transaction);
        budget.setSavedAmount(transaction.getAmount() + budget.getSavedAmount());
        oldTransaction.setAmount(transaction.getAmount());

        savingTransactionRepository.save(oldTransaction);
        savingBudgetRepository.save(budget);
    }

    public void deleteTransaction(Integer transactionId) {

        SavingTransaction transaction = savingTransactionRepository.findTransactionById(transactionId);
        if (transaction == null) throw new ApiException("Cannot find transaction with selected ID");

        savingTransactionRepository.delete(transaction);
    }

    public String getMonthlyDeposit(Integer userId) {

        String message = "Total deposit amount for this month is: ";
        Double total = getTotalSavingForBudgetThisMonth(userId);
        return total != null ? message + total : message + 0.0;
    }


    public SavingBudget validateTransactionAndGetBudget(SavingTransaction transaction) {

        User user = userRepository.findUsersById(transaction.getUserId());
        if (user == null) throw new ApiException("Cannot find user with selected ID");

        // TODO check if budget belong the user
        SavingBudget budget = savingBudgetRepository.findBudgetsById(transaction.getBudgetId());
        if (budget == null) throw new ApiException("Cannot find budget with selected ID");


        return budget;
    }


    public List<SavingTransaction> getAllByBudgetIdBetween(Integer budgetId) {
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = LocalDate.now();
        return savingTransactionRepository.getCategoryExpensesThisMonth(budgetId, start, end);
    }

    public List<SavingTransaction> getTransactionsByUserId(Integer userId) {
        return  savingTransactionRepository.findTransactionsByUserId(userId);
    }

    public List<SavingTransaction> getTransactionsByBudgetAndDateRange(Integer budgetId, LocalDate start, LocalDate end) {
        return savingTransactionRepository.findByBudgetIdAndCreatedDateBetween(budgetId, start, end);
    }

    public double getTotalSavingForBudgetThisMonth(Integer userId) {
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth());

        return savingTransactionRepository.getTotalAmountByTypeThisMonth(userId,start,end);
    }

}
