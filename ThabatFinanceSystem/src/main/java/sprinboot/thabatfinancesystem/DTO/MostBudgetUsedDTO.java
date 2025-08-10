package sprinboot.thabatfinancesystem.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MostBudgetUsedDTO {
    private Integer budgetId;
    private String  budgetName;
    private double  spentThisMonth;
    private double  targetAmount;
    private double  percentOfTarget;
}
