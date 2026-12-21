package ee.taltech.iti0302.backend.dto.loan;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplicationRequestDto {

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal amount;

    @NotNull
    @Min(1)
    @Max(360)
    private Integer termMonths;

    @NotBlank
    private String purpose;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal monthlyIncome;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal monthlyExpenses;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal existingLoanPayments;
}
