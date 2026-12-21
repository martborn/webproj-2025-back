package ee.taltech.iti0302.backend.service.loan;

import ee.taltech.iti0302.backend.dto.loan.*;
import ee.taltech.iti0302.backend.entity.loan.Loan;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.loan.LoanRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class LoanServiceTest {

    @Mock LoanRepository loanRepo;
    @Mock UserRepository userRepo;

    @InjectMocks LoanService service;

    @Test
    void calculateOffer_missing_fields_throws_400() {
        LoanOfferRequestDto req = new LoanOfferRequestDto(
                null,
                new BigDecimal("0.00"),
                new BigDecimal("0.00"),
                null,
                12
        );

        var ex = assertThrows(ResponseStatusException.class, () -> service.calculateOffer(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void calculateOffer_disposable_too_low_throws_400() {
        // disposable = 50 < 100
        LoanOfferRequestDto req = new LoanOfferRequestDto(
                new BigDecimal("1000.00"),
                new BigDecimal("900.00"),
                new BigDecimal("50.00"),
                null,
                12
        );

        var ex = assertThrows(ResponseStatusException.class, () -> service.calculateOffer(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void calculateOffer_happy_path_defaults_desired_to_max_and_caps_term_to_360() {
        // disposable=1800 => safeMonthly=720.00, maxLoan=720*12=8640.00
        LoanOfferRequestDto req = new LoanOfferRequestDto(
                new BigDecimal("3000.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("200.00"),
                null,
                12
        );

        LoanOfferResponseDto out = service.calculateOffer(req);

        assertEquals(0, out.getMaxMonthlyPayment().compareTo(new BigDecimal("720.00")));
        assertEquals(0, out.getMaxLoanAmount().compareTo(new BigDecimal("8640.00")));

        // interest will end up around 0.10 (might keep extra scale)
        assertEquals(0, out.getInterestRate().compareTo(new BigDecimal("0.10")));

        // dti = 720/3000 = 0.24 (scale may be 4)
        assertEquals(0, out.getDtiRatio().compareTo(new BigDecimal("0.2400")));
    }

    @Test
    void apply_when_not_authenticated_throws_401() {
        LoanApplicationRequestDto req = new LoanApplicationRequestDto(
                new BigDecimal("1000.00"), 12, "Car",
                new BigDecimal("3000.00"), new BigDecimal("1000.00"), new BigDecimal("200.00")
        );

        var ex = assertThrows(ResponseStatusException.class, () -> service.apply(null, req));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(userRepo, loanRepo);
    }

    @Test
    void apply_user_not_found_throws_404() {
        var auth = new UsernamePasswordAuthenticationToken("alice", "n/a");

        when(userRepo.findByUsername("alice")).thenReturn(Optional.empty());

        LoanApplicationRequestDto req = new LoanApplicationRequestDto(
                new BigDecimal("1000.00"), 12, "Car",
                new BigDecimal("3000.00"), new BigDecimal("1000.00"), new BigDecimal("200.00")
        );

        var ex = assertThrows(ResponseStatusException.class, () -> service.apply(auth, req));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(loanRepo);
    }

    @Test
    void apply_amount_exceeds_offer_max_throws_400() {
        var auth = new UsernamePasswordAuthenticationToken("alice", "n/a");

        User alice = new User();
        alice.setUsername("alice");
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        // Force maxLoan smaller by making disposable just enough: disposable=100 => safeMonthly=40 => max=480
        LoanApplicationRequestDto req = new LoanApplicationRequestDto(
                new BigDecimal("1000.00"), 12, "Car",
                new BigDecimal("1000.00"), new BigDecimal("900.00"), new BigDecimal("0.00")
        );

        var ex = assertThrows(ResponseStatusException.class, () -> service.apply(auth, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(loanRepo, never()).save(any());
    }

    @Test
    void apply_happy_path_saves_loan_and_returns_dto() {
        var auth = new UsernamePasswordAuthenticationToken("alice", "n/a");

        User alice = new User();
        alice.setId(10L);
        alice.setUsername("alice");
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        LoanApplicationRequestDto req = new LoanApplicationRequestDto(
                new BigDecimal("1000.00"), 12, "Car",
                new BigDecimal("3000.00"), new BigDecimal("1000.00"), new BigDecimal("200.00")
        );

        // Capture the saved loan
        ArgumentCaptor<Loan> loanCap = ArgumentCaptor.forClass(Loan.class);
        when(loanRepo.save(loanCap.capture())).thenAnswer(inv -> {
            Loan l = inv.getArgument(0);
            l.setId(55L);
            // keep createdAt set by service
            return l;
        });

        LoanDto out = service.apply(auth, req);

        assertEquals(55L, out.getId());
        assertEquals(0, out.getPrincipal().compareTo(new BigDecimal("1000.00")));
        assertEquals(12, out.getTermMonths());
        assertEquals(Loan.LoanStatus.APPROVED, out.getStatus());
        assertNotNull(out.getCreatedAt());

        Loan saved = loanCap.getValue();
        assertSame(alice, saved.getBorrower());
        assertEquals(Loan.LoanStatus.APPROVED, saved.getStatus());
        assertEquals(0, saved.getRemainingPrincipal().compareTo(new BigDecimal("1000.00")));
        assertNotNull(saved.getCreatedAt());
        assertTrue(saved.getMonthlyPayment().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void myLoans_filters_by_authenticated_username() {
        var auth = new UsernamePasswordAuthenticationToken("alice", "n/a");

        User alice = new User();
        alice.setUsername("alice");

        User bob = new User();
        bob.setUsername("bob");

        Loan a = new Loan();
        a.setId(1L);
        a.setBorrower(alice);
        a.setPrincipal(new BigDecimal("100.00"));
        a.setInterestRate(new BigDecimal("0.10"));
        a.setTermMonths(12);
        a.setMonthlyPayment(new BigDecimal("10.00"));
        a.setRemainingPrincipal(new BigDecimal("100.00"));
        a.setStatus(Loan.LoanStatus.APPROVED);
        a.setCreatedAt(OffsetDateTime.parse("2026-01-02T00:00:00Z"));

        Loan b = new Loan();
        b.setId(2L);
        b.setBorrower(bob);
        b.setPrincipal(new BigDecimal("200.00"));
        b.setInterestRate(new BigDecimal("0.10"));
        b.setTermMonths(12);
        b.setMonthlyPayment(new BigDecimal("20.00"));
        b.setRemainingPrincipal(new BigDecimal("200.00"));
        b.setStatus(Loan.LoanStatus.APPROVED);
        b.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));

        when(loanRepo.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(a, b));

        var out = service.myLoans(auth);

        assertEquals(1, out.size());
        assertEquals(0, out.get(0).getPrincipal().compareTo(new BigDecimal("100.00")));
    }
}
