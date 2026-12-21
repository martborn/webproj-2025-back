package ee.taltech.iti0302.backend.dto.transaction;

import ee.taltech.iti0302.backend.entity.enums.TransactionStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransactionDto(
        Long id,
        String senderAccount,
        String recipientAccount,
        String senderName,
        String recipientName,
        BigDecimal amount,
        String description,
        TransactionStatus status,
        OffsetDateTime createdAt
) {}
