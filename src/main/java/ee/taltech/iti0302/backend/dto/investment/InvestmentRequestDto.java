package ee.taltech.iti0302.backend.dto.investment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class InvestmentRequestDto {

    @NotNull
    private Long userId;

    @NotNull
    private Long startupId;

    @NotNull
    @Positive
    private BigDecimal amount;
}
