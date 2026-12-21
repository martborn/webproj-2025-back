package ee.taltech.iti0302.backend.service.insurance;

import ee.taltech.iti0302.backend.dto.insurance.InsurancePolicyCreateDto;
import ee.taltech.iti0302.backend.dto.insurance.InsurancePolicyDto;
import ee.taltech.iti0302.backend.entity.insurance.InsurancePolicy;
import ee.taltech.iti0302.backend.entity.insurance.PolicyStatus;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.insurance.InsurancePolicyRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class InsuranceService {

    private final InsurancePolicyRepository repo;
    private final UserRepository userRepo;

    public InsuranceService(InsurancePolicyRepository repo, UserRepository userRepo) {
        this.repo = repo;
        this.userRepo = userRepo;
    }

    private static final String USER_NOT_FOUND_MESSAGE = "User not found";

    @Transactional
    public InsurancePolicyDto createForMe(String username, InsurancePolicyCreateDto dto) {
        User me = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, USER_NOT_FOUND_MESSAGE));

        // Basic date check
        if (dto.endDate() != null && dto.endDate().isBefore(dto.startDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date must be after start date");
        }

        // Validate product & compute premium
        String product = dto.productCode().trim().toUpperCase();
        BigDecimal premium = computePremium(product, dto.coverageAmount());

        // Optional: default endDate (e.g., 1 year) if not provided
        OffsetDateTime end = dto.endDate();
        if (end == null) {
            end = dto.startDate().plusYears(1);
        }

        // Generate unique policy number
        String policyNumber = generateUniquePolicyNumber();

        InsurancePolicy p = new InsurancePolicy();
        p.setUser(me);
        // store chosen product into provider column
        p.setProvider(product);
        p.setPolicyNumber(policyNumber);
        p.setPremium(premium.setScale(2, RoundingMode.HALF_UP));
        p.setCoverageAmount(dto.coverageAmount().setScale(2, RoundingMode.HALF_UP));
        p.setStartDate(dto.startDate());
        p.setEndDate(end);
        p.setStatus(PolicyStatus.ACTIVE);

         if (me.getAccount().compareTo(p.getPremium()) < 0) {
             throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient funds for premium");
         }
         me.setAccount(me.getAccount().subtract(p.getPremium()));
         userRepo.save(me);

        return toDto(repo.save(p));
    }

    private String generateUniquePolicyNumber() {
        // Simple UUID-based; loops are extremely unlikely, but we ensure uniqueness
        for (int i = 0; i < 5; i++) {
            String candidate = UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
            if (!repo.existsByPolicyNumber(candidate)) return candidate;
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not allocate policy number");
    }

    private BigDecimal computePremium(String productCode, BigDecimal coverage) {
        if (coverage == null || coverage.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coverage must be positive");
        }
        BigDecimal rate;
        // Keep FE/BE in sync with product names used in the UI
        switch (productCode) {
            case "ACCIDENT" -> rate = new BigDecimal("0.005"); // 0.5% of coverage
            case "TRAVEL"   -> rate = new BigDecimal("0.003"); // 0.3%
            case "DEVICE"   -> rate = new BigDecimal("0.010"); // 1.0%
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown product: " + productCode);
        }
        return coverage.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public List<InsurancePolicyDto> listMine(String username) {
        User me = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, USER_NOT_FOUND_MESSAGE));
        return repo.findByUserOrderByCreatedAtDesc(me).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public InsurancePolicyDto getMine(String username, Long id) {
        User me = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, USER_NOT_FOUND_MESSAGE));
        InsurancePolicy p = repo.findByIdAndUser(id, me)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy not found"));
        return toDto(p);
    }

    @Transactional
    public InsurancePolicyDto cancelMine(String username, Long id) {
        User me = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, USER_NOT_FOUND_MESSAGE));
        InsurancePolicy p = repo.findByIdAndUser(id, me)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy not found"));

        if (p.getStatus() != PolicyStatus.ACTIVE && p.getStatus() != PolicyStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Policy cannot be canceled");
        }
        p.setStatus(PolicyStatus.CANCELLED);
        return toDto(p);
    }

    private InsurancePolicyDto toDto(InsurancePolicy p) {
        return new InsurancePolicyDto(
                p.getId(),
                p.getProvider(),          // product code stored in provider column
                p.getPolicyNumber(),
                p.getPremium(),
                p.getCoverageAmount(),
                p.getStartDate(),
                p.getEndDate(),
                p.getStatus(),
                p.getCreatedAt()
        );
    }
}
