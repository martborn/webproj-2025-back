package ee.taltech.iti0302.backend.service.investment;

import ee.taltech.iti0302.backend.dto.investment.InvestmentRequestDto;
import ee.taltech.iti0302.backend.dto.investment.InvestmentResponseDto;
import ee.taltech.iti0302.backend.entity.investment.Investment;
import ee.taltech.iti0302.backend.entity.startup.Startup;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.mapper.investment.InvestmentMapper;
import ee.taltech.iti0302.backend.repository.investment.InvestmentRepository;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import ee.taltech.iti0302.backend.specifications.investment.InvestmentSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class InvestmentService {

    private final InvestmentRepository investmentRepo;
    private final UserRepository userRepo;
    private final StartupRepository startupRepo;
    private final InvestmentMapper mapper;

    public InvestmentService(InvestmentRepository investmentRepo,
                             UserRepository userRepo,
                             StartupRepository startupRepo,
                             InvestmentMapper mapper) {
        this.investmentRepo = investmentRepo;
        this.userRepo = userRepo;
        this.startupRepo = startupRepo;
        this.mapper = mapper;
    }

    @Transactional
    public void delete(Long id) {
        if (!investmentRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Investment not found");
        }
        investmentRepo.deleteById(id);
    }

    @Transactional
    public InvestmentResponseDto invest(InvestmentRequestDto req) {
        User user = userRepo.findById(req.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Startup startup = startupRepo.findById(req.getStartupId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Startup not found"));

        BigDecimal amount = req.getAmount();
        if (amount == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount is required");
        }

        if (startup.getMinTicket() == null || startup.getMaxTicket() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Startup ticket range is not configured");
        }

        if (amount.compareTo(startup.getMinTicket()) < 0 || amount.compareTo(startup.getMaxTicket()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Investment outside allowed range");
        }

        if (user.getAccount() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User account balance is not available");
        }

        if (user.getAccount().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient funds");
        }

        if (startup.getRaised() == null) {
            startup.setRaised(BigDecimal.ZERO);
        }

        user.setAccount(user.getAccount().subtract(amount));
        startup.setRaised(startup.getRaised().add(amount));

        Investment investment = new Investment(user, startup, amount, Instant.now());
        investmentRepo.save(investment);

        return new InvestmentResponseDto(
                investment.getId(),
                user.getId(),
                startup.getId(),
                amount,
                investment.getCreatedAt(),
                user.getAccount(),
                startup.getRaised()
        );
    }

    @Transactional(readOnly = true)
    public Page<InvestmentResponseDto> list(Long userId, Long startupId, Pageable pageable) {
        Specification<Investment> spec = (root, query, cb) -> cb.conjunction();
        spec = spec.and(InvestmentSpecifications.hasUserId(userId));
        spec = spec.and(InvestmentSpecifications.hasStartupId(startupId));

        return investmentRepo.findAll(spec, pageable).map(mapper::toResponse);
    }
}
