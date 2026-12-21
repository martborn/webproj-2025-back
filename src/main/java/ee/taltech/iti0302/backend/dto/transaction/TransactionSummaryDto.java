package ee.taltech.iti0302.backend.dto.transaction;

import java.math.BigDecimal;

public record TransactionSummaryDto(
        BigDecimal sent,
        BigDecimal received,
        BigDecimal net
) {}
