package sprinboot.thabatfinancesystem.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotEmpty(message = "Name must not be empty")
    @Size(min = 3, max = 20, message = "Name length must be between 3 and 20")
    @Column(columnDefinition = "varchar(20) not null")
    private String name;

    @Email(message = "Email should be valid")
    @NotEmpty(message = "Email must not be empty")
    @Column(columnDefinition = "varchar(30) not null unique")
    private String email;

    @NotEmpty(message = "Password must not be empty")
    @Size(min = 6, max = 30, message = "Password length must be between 6 and 30")
    @Column(columnDefinition = "varchar(30) not null")
    private String password;

    @NotNull(message = "Balance cannot be null")
    @PositiveOrZero(message = "Balance cannot be negative")
    @Column(columnDefinition = "double not null")
    private Double balance;
}
