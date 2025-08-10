package sprinboot.thabatfinancesystem.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;
import sprinboot.thabatfinancesystem.API.ApiResponse;
import sprinboot.thabatfinancesystem.Model.SavingBudget;
import sprinboot.thabatfinancesystem.Service.SavingBudgetService;


@RestController
@RequestMapping("/api/v1/saving-budget")
@RequiredArgsConstructor
public class SavingBudgetController {

    private final SavingBudgetService savingBudgetService;

    @GetMapping("/get")
    public ResponseEntity<?> getAllSavingBudget() {
        return ResponseEntity.ok(savingBudgetService.getAllSavingBudget());
    }


    @PostMapping("/add")
    public ResponseEntity<?> addSavingBudget(@Valid @RequestBody SavingBudget savingBudget, Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        savingBudgetService.addSavingBudget(savingBudget);
        return ResponseEntity.status(200).body(new ApiResponse("New saving budget added successfully "));
    }


    @PutMapping("/update/{id}")
    public ResponseEntity<?> updateSavingBudget(@PathVariable Integer id,
                                                @Valid @RequestBody SavingBudget savingBudget, Errors errors) {

        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(errors.getFieldError().getDefaultMessage());
        }
        savingBudgetService.updateSavingBudget(id, savingBudget);
        return ResponseEntity.status(200).body(new ApiResponse("Saving budget updated successfully"));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteBudget(@PathVariable Integer id) {
        savingBudgetService.deleteSavingBudget(id);
        return ResponseEntity.status(200).body(new ApiResponse("Budget deleted successfully"));
    }

    @GetMapping("/get-by-id/{id}")
    public ResponseEntity<?> getBudgetById(@PathVariable Integer id) {
        SavingBudget savingBudget = savingBudgetService.getSavingBudgetById(id);
        return ResponseEntity.status(200).body(savingBudget);
    }

    @GetMapping("/saving-status/{id}")
    public ResponseEntity<?> getSavingStatus(@PathVariable Integer id) {
        return ResponseEntity.ok(new ApiResponse(savingBudgetService.getSavingBudgetStatus(id)));
    }
}
