package ee.taltech.iti0302.backend.dto.loan;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoanOfferResponseDto {
    private BigDecimal maxLoanAmount;
    private BigDecimal maxMonthlyPayment;
    private BigDecimal interestRate;    // yearly, 0.04 = 4%
    private BigDecimal dtiRatio;        // 0.25 = 25%
}
