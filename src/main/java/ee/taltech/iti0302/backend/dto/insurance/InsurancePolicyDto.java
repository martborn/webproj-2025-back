package ee.taltech.iti0302.backend.dto.insurance;

import ee.taltech.iti0302.backend.entity.insurance.PolicyStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InsurancePolicyDto(
        Long id,
        String provider,
        String policyNumber,
        BigDecimal premium,
        BigDecimal coverageAmount,
        OffsetDateTime startDate,
        OffsetDateTime endDate,
        PolicyStatus status,
        OffsetDateTime createdAt
) { }
