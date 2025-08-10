package sprinboot.thabatfinancesystem.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class ExpenseTransaction {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotNull(message = "User ID must not be null")
    @Column(columnDefinition = "int not null")
    private Integer userId;

    @NotNull(message = "Budget ID must not be null")
    @Column(columnDefinition = "int not null")
    private Integer budgetId;

    @NotNull(message = "Amount must not be null")
    @Column(columnDefinition = "int not null")
    private Double amount;

    @CreatedDate
    @NotNull(message = "Created date must not be empty")
    @Column(columnDefinition = "date not null")
    private LocalDate createdDate;
}
