package sprinboot.thabatfinancesystem.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;
import sprinboot.thabatfinancesystem.API.ApiResponse;
import sprinboot.thabatfinancesystem.DTO.ExpenseBudgetDTO;
import sprinboot.thabatfinancesystem.DTO.MostBudgetUsedDTO;
import sprinboot.thabatfinancesystem.Model.ExpenseBudget;
import sprinboot.thabatfinancesystem.Service.ExpenseBudgetService;


@RestController
@RequestMapping("/api/v1/expense-budget")
@RequiredArgsConstructor
public class ExpenseBudgetController {

    private final ExpenseBudgetService expenseBudgetService;


    @GetMapping("/get")
    public ResponseEntity<?> getAllBudgets() {
        return ResponseEntity.status(200).body(expenseBudgetService.getAllExpenseBudget());
    }


    @PostMapping("/add")
    public ResponseEntity<?> addBudget(@Valid @RequestBody ExpenseBudget expenseBudget, Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        return ResponseEntity.status(200).body(new ApiResponse("New budget added successfully " + expenseBudgetService.addExpenseBudget(expenseBudget)));
    }


    @PutMapping("/update/{id}")
    public ResponseEntity<?> updateBudget(@PathVariable Integer id,
                                          @Valid @RequestBody ExpenseBudget expenseBudget, Errors errors) {

        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        expenseBudgetService.updateExpenseBudget(id, expenseBudget);
        return ResponseEntity.status(200).body(new ApiResponse("Budget updated successfully"));
    }


    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteBudget(@PathVariable Integer id) {
        expenseBudgetService.deleteExpenseBudget(id);
        return ResponseEntity.status(200).body(new ApiResponse("Budget deleted successfully"));
    }


    @GetMapping("/get-by-id/{id}")
    public ResponseEntity<?> getBudgetById(@PathVariable Integer id) {
        ExpenseBudgetDTO expenseBudget = expenseBudgetService.getExpenseBudgetByIdDTO(id);
        return ResponseEntity.status(200).body(expenseBudget);
    }

    @GetMapping("/budget-status/{id}")
    public ResponseEntity<?> getBudgetStatus(@PathVariable Integer id) {
        String budget = expenseBudgetService.getExpenseBudgetStatus(id);
        return ResponseEntity.status(200).body(new ApiResponse(budget));
    }

    @GetMapping("/exceeds-balance/{id}")
    public ResponseEntity<?> checkIfBudgetsExceedsBalance(@PathVariable Integer id) {
        String budget = expenseBudgetService.checkIfBudgetsExceedBalance(id);
        return ResponseEntity.status(200).body(new ApiResponse(budget));
    }

    @GetMapping("/most-used/{userId}")
    public ResponseEntity<?> getMostUsedBudget(@PathVariable Integer userId) {
        MostBudgetUsedDTO expenseBudget = expenseBudgetService.mostUsedThisMonth(userId);
        return ResponseEntity.status(200).body(expenseBudget);
    }

    @GetMapping("/by-userid/{userId}")
    public ResponseEntity<?> getBudgetsByUserId(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(expenseBudgetService.getExpenseBudgetByUserId(userId));
    }

    @GetMapping("/daily-limit/{id}")
    public ResponseEntity<?> getAllowedDailyLimit(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(expenseBudgetService.getAllowedDailyLimit(id));
    }

    @GetMapping("/no-transaction/{userId}")
    public ResponseEntity<?> getBudgetsWithNoTransaction(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(expenseBudgetService.withNoTransactionThisMonth(userId));
    }


}
