package sprinboot.thabatfinancesystem.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DailyLimitDTO {
    private String budgetName;
    private double targetAmount;
    private String spentThisMonth;
    private String remainingAmount;
    private long daysLeft;
    private String allowedDailyLimit;
}
