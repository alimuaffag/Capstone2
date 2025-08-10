package sprinboot.thabatfinancesystem.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class ExpenseBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotNull(message = "User id is required")
    @Column(columnDefinition = "int not null")
    private Integer userId;

    @NotEmpty(message = "Title must not be empty")
    @Size(min = 3, max = 30, message = "Title length must be between 3 and 30")
    @Column(columnDefinition = "varchar(30) not null")
    private String title;

    @NotNull(message = "Total limit cannot be null")
    @PositiveOrZero(message = "Total limit must be 0 or greater")
    @Column(columnDefinition = "double not null")
    private Double totalLimit;


    @PositiveOrZero(message = "Current spending must be 0 or greater")
    @Column(columnDefinition = "double")
    private Double currentSpending = 0.0;

    @NotNull(message = "Percentage to notify must not be null")
    private Double percentegeToNotify;

}
