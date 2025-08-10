package sprinboot.thabatfinancesystem.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;
import sprinboot.thabatfinancesystem.API.ApiResponse;
import sprinboot.thabatfinancesystem.Model.SavingTransaction;
import sprinboot.thabatfinancesystem.Service.SavingTransactionService;

@RestController
@RequestMapping("/api/v1/saving-transaction")
@RequiredArgsConstructor
public class SavingTransactionController {


    private final SavingTransactionService savingTransactionService;


    @GetMapping("/get")
    public ResponseEntity<?> getAllTransactions() {
        return ResponseEntity.status(200).body(savingTransactionService.getAllTransaction());
    }

    @PostMapping("/add")
    public ResponseEntity<?> addTransaction(@Valid @RequestBody SavingTransaction transaction, Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        savingTransactionService.addNewTransaction(transaction);
        return ResponseEntity.status(200).body(new ApiResponse("Transaction added successfully"));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<?> updateTransaction(@PathVariable Integer id,
                                               @Valid @RequestBody SavingTransaction transaction, Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        savingTransactionService.updateTransaction(id, transaction);
        return ResponseEntity.status(200).body(new ApiResponse("Transaction updated successfully"));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteTransaction(@PathVariable Integer id) {
        savingTransactionService.deleteTransaction(id);
        return ResponseEntity.status(200).body(new ApiResponse("Transaction deleted successfully"));
    }

    @GetMapping("/total-deposit/{userId}")
    public ResponseEntity<?> getMonthlyExpense(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(new ApiResponse(savingTransactionService.getMonthlyDeposit(userId)));
    }

    @GetMapping("/by-budget/{budgetId}")
    public ResponseEntity<?> getAllByBudgetIdBetween(@PathVariable Integer budgetId) {
        return ResponseEntity.status(200).body(savingTransactionService.getAllByBudgetIdBetween(budgetId));
    }


}
