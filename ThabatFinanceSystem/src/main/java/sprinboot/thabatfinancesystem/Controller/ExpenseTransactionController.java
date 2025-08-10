package sprinboot.thabatfinancesystem.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;
import sprinboot.thabatfinancesystem.API.ApiResponse;
import sprinboot.thabatfinancesystem.Model.ExpenseTransaction;
import sprinboot.thabatfinancesystem.Service.ExpenseTransactionService;

@RestController
@RequestMapping("/api/v1/expense-transaction")
@RequiredArgsConstructor
public class ExpenseTransactionController {


    private final ExpenseTransactionService expenseTransactionService;


    @GetMapping("/get")
    public ResponseEntity<?> getAllTransactions() {
        return ResponseEntity.status(200).body(expenseTransactionService.getAllTransaction());
    }

    @PostMapping("/add")
    public ResponseEntity<?> addTransaction(@Valid @RequestBody ExpenseTransaction transaction, Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        expenseTransactionService.addNewTransaction(transaction);
        return ResponseEntity.status(200).body(new ApiResponse("Transaction added successfully"));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<?> updateTransaction(@PathVariable Integer id,
                                               @Valid @RequestBody ExpenseTransaction transaction, Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        expenseTransactionService.updateTransaction(id, transaction);
        return ResponseEntity.status(200).body(new ApiResponse("Transaction updated successfully"));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteTransaction(@PathVariable Integer id) {
        expenseTransactionService.deleteTransaction(id);
        return ResponseEntity.status(200).body(new ApiResponse("Transaction deleted successfully"));
    }


    @GetMapping("/total-expense/{userId}")
    public ResponseEntity<?> getMonthlyExpense(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(new ApiResponse(expenseTransactionService.getMonthlyExpense(userId)));
    }

    @GetMapping("/by-budget/{budgetId}")
    public ResponseEntity<?> getAllByBudgetIdBetween(@PathVariable Integer budgetId) {
        return ResponseEntity.status(200).body(expenseTransactionService.getAllByBudgetIdBetween(budgetId));
    }


}
