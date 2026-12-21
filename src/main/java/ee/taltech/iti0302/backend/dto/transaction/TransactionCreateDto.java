package ee.taltech.iti0302.backend.dto.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TransactionCreateDto(
        @NotBlank String senderAccount,
        @NotBlank String recipientAccount,
        @NotNull @DecimalMin("0.01") @Digits(integer=17, fraction=2) BigDecimal amount,
        @Size(max = 255) String description
) {}
