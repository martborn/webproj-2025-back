package ee.taltech.iti0302.backend.dto.insurance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InsurancePolicyCreateDto(
        // FE sends this (ACCIDENT | TRAVEL | DEVICE)
        @NotBlank String productCode,

        // user chooses coverage; server validates & prices
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2)
        BigDecimal coverageAmount,

        @NotNull OffsetDateTime startDate,
        OffsetDateTime endDate
) { }
