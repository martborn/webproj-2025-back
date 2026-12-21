package ee.taltech.iti0302.backend.dto.loan;

import ee.taltech.iti0302.backend.entity.loan.Loan;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoanDto {
    private Long id;
    private BigDecimal principal;
    private BigDecimal interestRate;
    private Integer termMonths;
    private BigDecimal monthlyPayment;
    private BigDecimal remainingPrincipal;
    private Loan.LoanStatus status;
    private OffsetDateTime createdAt;
}
