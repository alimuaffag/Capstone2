package sprinboot.thabatfinancesystem.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class SavingBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotNull(message = "User id is required")
    @Column(columnDefinition = "int not null")
    private Integer userId;

    @NotEmpty(message = "Goal name must not be empty")
    @Size(min = 3, max = 30, message = "Goal name length must be between 3 and 30")
    @Column(columnDefinition = "varchar(30) not null")
    private String goalName;

    @NotNull(message = "Target amount cannot be null")
    @Positive(message = "Target amount must be greater than 0")
    @Column(columnDefinition = "double not null")
    private Double targetAmount;


    @PositiveOrZero(message = "Saved amount must be 0 or greater")
    @Column(columnDefinition = "double")
    private Double savedAmount = 0.0;

    @NotNull(message = "Percentage to notify must not be null")
    private Double percentegeToNotify;
}
