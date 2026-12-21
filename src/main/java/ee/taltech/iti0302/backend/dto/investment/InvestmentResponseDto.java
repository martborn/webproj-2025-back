package ee.taltech.iti0302.backend.dto.investment;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.math.BigDecimal;
import java.time.Instant;

@Data
@AllArgsConstructor
public class InvestmentResponseDto {
    private Long investmentId;
    private Long userId;
    private Long startupId;
    private BigDecimal amount;
    private Instant timestamp;
    private BigDecimal userNewBalance;
    private BigDecimal startupNewRaised;
}
