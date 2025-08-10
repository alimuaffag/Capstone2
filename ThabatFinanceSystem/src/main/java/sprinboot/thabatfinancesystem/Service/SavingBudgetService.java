package sprinboot.thabatfinancesystem.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sprinboot.thabatfinancesystem.API.ApiException;
import sprinboot.thabatfinancesystem.Model.ExpenseBudget;
import sprinboot.thabatfinancesystem.Model.SavingBudget;
import sprinboot.thabatfinancesystem.Repository.SavingBudgetRepository;
import sprinboot.thabatfinancesystem.Repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SavingBudgetService {

    private final SavingBudgetRepository savingBudgetRepository;
    private final UserRepository userRepository;

    public List<SavingBudget> getAllSavingBudget() {
        return savingBudgetRepository.findAll();
    }

    public List<SavingBudget> getSavingBudgetByUserId(Integer userId) {
        return savingBudgetRepository.findAllByUserId(userId);
    }

    public SavingBudget getSavingBudgetById(Integer id) {
        return savingBudgetRepository.findById(id)
                .orElseThrow(() -> new ApiException("Cannot find saving budget with the selected ID"));
    }

    public void addSavingBudget(SavingBudget savingBudget) {
        userRepository.findById(savingBudget.getUserId()).orElseThrow(() ->
                new ApiException("Cannot find user with ID " + savingBudget.getUserId()));

        if (savingBudgetRepository.existsByUserIdAndGoalName(savingBudget.getUserId(), savingBudget.getGoalName())) {
            throw new ApiException("SavingBudget with this goal name already exists for the user");
        }

        savingBudgetRepository.save(savingBudget);
    }

    public void updateSavingBudget(Integer id, SavingBudget savingBudget) {
        SavingBudget oldsavingBudget = savingBudgetRepository.findById(id).orElseThrow(() ->
                new ApiException("Cannot find budget with the selected ID"));


        oldsavingBudget.setGoalName(savingBudget.getGoalName());
        oldsavingBudget.setTargetAmount(savingBudget.getTargetAmount());
        oldsavingBudget.setSavedAmount(savingBudget.getSavedAmount());
        savingBudgetRepository.save(oldsavingBudget);
    }

    public void deleteSavingBudget(Integer id) {
        SavingBudget savingBudget = savingBudgetRepository.findById(id).orElseThrow(() ->
                new ApiException("Cannot find budget with the selected ID"));
        savingBudgetRepository.delete(savingBudget);
    }

    public String getSavingBudgetStatus(Integer id) {
        SavingBudget savingBudget = getSavingBudgetById(id);

        double remaining = savingBudget.getTargetAmount() - savingBudget.getSavedAmount();
        if (remaining > 0) {
            double percentageRemaining = (remaining / savingBudget.getTargetAmount()) * 100.0;
            return String.format("You still need %.2f to reach your goal (%.2f%% remaining).", remaining, percentageRemaining);
        } else if (remaining == 0) {
            return "Congratulations, you've reached your savings goal!";
        } else {
            return String.format("You've exceeded your savings goal by %.2f.", Math.abs(remaining));
        }
    }
}
