package sprinboot.thabatfinancesystem.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExpenseBudgetDTO {
    private Integer id;
    private String title;
    private double totalLimit;
    private double currentSpending;
    private double percentegeToNotify;
}
