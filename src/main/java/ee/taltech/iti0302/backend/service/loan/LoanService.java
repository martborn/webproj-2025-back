package ee.taltech.iti0302.backend.service.loan;

import ee.taltech.iti0302.backend.dto.loan.*;
import ee.taltech.iti0302.backend.entity.loan.Loan;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.loan.LoanRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;
    private final UserRepository userRepository;

    private String requireUsername(Authentication auth) {
        if (auth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return auth.getName();
    }

    public LoanOfferResponseDto calculateOffer(LoanOfferRequestDto req) {
        BigDecimal income = req.getMonthlyIncome();
        BigDecimal expenses = req.getMonthlyExpenses();
        BigDecimal existing = req.getExistingLoanPayments();
        Integer termMonths = req.getTermMonths();

        if (income == null || expenses == null || existing == null || termMonths == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Income, expenses, existing loans and term are required");
        }

        BigDecimal disposable = income.subtract(expenses).subtract(existing);

        if (disposable.compareTo(BigDecimal.valueOf(100)) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Disposable income is too low for any loan.");
        }

        int months = Math.min(termMonths, 360);

        BigDecimal safeMonthlyPayment = disposable
                .multiply(BigDecimal.valueOf(0.4))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal maxLoanAmount = safeMonthlyPayment
                .multiply(BigDecimal.valueOf(months))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal requested = req.getDesiredAmount() != null ? req.getDesiredAmount() : maxLoanAmount;

        if (requested.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Desired amount must be positive.");
        }
        if (requested.compareTo(maxLoanAmount) > 0) {
            requested = maxLoanAmount;
        }

        BigDecimal utilisationRatio = requested.divide(maxLoanAmount, 4, RoundingMode.HALF_UP);

        BigDecimal baseRate = BigDecimal.valueOf(0.04);
        BigDecimal riskAddOn = utilisationRatio.multiply(BigDecimal.valueOf(0.06));
        BigDecimal interest = baseRate.add(riskAddOn);

        if (interest.compareTo(BigDecimal.valueOf(0.20)) > 0) interest = BigDecimal.valueOf(0.20);
        if (interest.compareTo(BigDecimal.valueOf(0.04)) < 0) interest = BigDecimal.valueOf(0.04);

        BigDecimal dti = safeMonthlyPayment.divide(
                income.max(BigDecimal.ONE),
                4,
                RoundingMode.HALF_UP
        );

        return new LoanOfferResponseDto(
                maxLoanAmount,
                safeMonthlyPayment,
                interest,
                dti
        );
    }

    @Transactional
    public LoanDto apply(Authentication auth, LoanApplicationRequestDto req) {
        String username = requireUsername(auth);

        User borrower = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found: " + username));

        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive.");
        }
        if (req.getTermMonths() == null || req.getTermMonths() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Term months must be positive.");
        }

        LoanOfferRequestDto offerReq = new LoanOfferRequestDto(
                req.getMonthlyIncome(),
                req.getMonthlyExpenses(),
                req.getExistingLoanPayments(),
                req.getAmount(),
                req.getTermMonths()
        );

        LoanOfferResponseDto offer = calculateOffer(offerReq);

        if (req.getAmount().compareTo(offer.getMaxLoanAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Requested amount exceeds maximum allowed.");
        }

        BigDecimal monthlyPayment = amortise(
                req.getAmount(),
                offer.getInterestRate(),
                req.getTermMonths()
        );

        Loan loan = new Loan();
        loan.setBorrower(borrower);
        loan.setPrincipal(req.getAmount().setScale(2, RoundingMode.HALF_UP));
        loan.setInterestRate(offer.getInterestRate());
        loan.setTermMonths(req.getTermMonths());
        loan.setMonthlyPayment(monthlyPayment);
        loan.setRemainingPrincipal(loan.getPrincipal());
        loan.setStatus(Loan.LoanStatus.APPROVED);
        loan.setCreatedAt(OffsetDateTime.now());

        Loan saved = loanRepository.save(loan);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<LoanDto> myLoans(Authentication auth) {
        String username = requireUsername(auth);

        return loanRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .filter(loan -> loan.getBorrower() != null
                        && username.equals(loan.getBorrower().getUsername()))
                .map(this::toDto)
                .toList();
    }

    private BigDecimal amortise(BigDecimal principal, BigDecimal yearlyRate, int months) {
        if (principal == null || months <= 0) return BigDecimal.ZERO;

        BigDecimal monthlyRate = yearlyRate.divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);

        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }

        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate);
        BigDecimal pow = onePlusR.pow(months);
        BigDecimal numerator = principal.multiply(monthlyRate).multiply(pow);
        BigDecimal denominator = pow.subtract(BigDecimal.ONE);

        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }

    private LoanDto toDto(Loan loan) {
        return new LoanDto(
                loan.getId(),
                loan.getPrincipal(),
                loan.getInterestRate(),
                loan.getTermMonths(),
                loan.getMonthlyPayment(),
                loan.getRemainingPrincipal(),
                loan.getStatus(),
                loan.getCreatedAt()
        );
    }
}
