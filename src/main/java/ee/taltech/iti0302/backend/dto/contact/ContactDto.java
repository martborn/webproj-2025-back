package ee.taltech.iti0302.backend.dto.contact;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ContactDto(
        String accountNumber,
        String fullName,
        OffsetDateTime lastUsed,
        Long times,
        BigDecimal totalSent
) {}
