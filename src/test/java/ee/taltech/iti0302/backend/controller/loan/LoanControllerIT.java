package ee.taltech.iti0302.backend.controller.loan;

import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.entity.loan.Loan;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.loan.LoanRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoanControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired private UserRepository userRepo;
    @Autowired private LoanRepository loanRepo;

    @BeforeEach
    void setup() {
        // FK: loans.borrower_id -> users.id
        loanRepo.deleteAll();
        userRepo.deleteAll();

        User alice = new User();
        alice.setUsername("alice");
        alice.setEmail("alice@taltech.ee");
        alice.setPassword("pw");
        alice.setFullName("Alice A");
        alice.setAccountNumber("EE111");
        alice.setAccount(new BigDecimal("1000.00"));
        userRepo.save(alice);
    }

    // POST /api/loans/offer (auth not required)
    @Test
    void offer_returns_200_and_calculates_expected_numbers() throws Exception {
        String body = """
        {
          "monthlyIncome": 3000.00,
          "monthlyExpenses": 1000.00,
          "existingLoanPayments": 200.00,
          "desiredAmount": null,
          "termMonths": 12
        }
        """;

        mvc.perform(post("/api/loans/offer")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))

                // disposable=1800 => safeMonthly=720.00, maxLoan=8640.00
                .andExpect(jsonPath("$.maxMonthlyPayment", is(720.00)))
                .andExpect(jsonPath("$.maxLoanAmount", is(8640.00)))

                // utilisation=1.0 => rate 0.04 + 0.06 = 0.10 (might serialize as 0.100000 but parsed as 0.1)
                .andExpect(jsonPath("$.interestRate", is(0.1)))

                // dti = 720/3000 = 0.24 (might serialize 0.2400 but parsed as 0.24)
                .andExpect(jsonPath("$.dtiRatio", is(0.24)));
    }

    // POST /api/loans/apply
    @Test
    void apply_returns_200_and_creates_loan() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();

        String body = """
        {
          "amount": 1000.00,
          "termMonths": 12,
          "purpose": "Car",
          "monthlyIncome": 3000.00,
          "monthlyExpenses": 1000.00,
          "existingLoanPayments": 200.00
        }
        """;

        mvc.perform(post("/api/loans/apply")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.principal", is(1000.00)))
                .andExpect(jsonPath("$.termMonths", is(12)))
                .andExpect(jsonPath("$.status", is("APPROVED")))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.remainingPrincipal", is(1000.00)))
                .andExpect(jsonPath("$.monthlyPayment").isNumber());

        // sanity: loan exists in DB for alice
        Loan saved = loanRepo.findAllByOrderByCreatedAtDesc().get(0);
        // borrower must match alice (FK)
        org.junit.jupiter.api.Assertions.assertEquals(alice.getId(), saved.getBorrower().getId());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("1000.00"), saved.getPrincipal());
    }

    // GET /api/loans/my
    @Test
    void myLoans_returns_only_authenticated_users_loans() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();

        // seed another user + loans
        User bob = new User();
        bob.setUsername("bob");
        bob.setEmail("bob@taltech.ee");
        bob.setPassword("pw");
        bob.setFullName("Bob B");
        bob.setAccountNumber("EE222");
        bob.setAccount(new BigDecimal("1000.00"));
        userRepo.save(bob);

        Loan a = new Loan();
        a.setBorrower(alice);
        a.setPrincipal(new BigDecimal("100.00"));
        a.setInterestRate(new BigDecimal("0.10"));
        a.setTermMonths(12);
        a.setMonthlyPayment(new BigDecimal("10.00"));
        a.setRemainingPrincipal(new BigDecimal("100.00"));
        a.setStatus(Loan.LoanStatus.APPROVED);
        a.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        loanRepo.save(a);

        Loan b = new Loan();
        b.setBorrower(bob);
        b.setPrincipal(new BigDecimal("200.00"));
        b.setInterestRate(new BigDecimal("0.10"));
        b.setTermMonths(12);
        b.setMonthlyPayment(new BigDecimal("20.00"));
        b.setRemainingPrincipal(new BigDecimal("200.00"));
        b.setStatus(Loan.LoanStatus.APPROVED);
        b.setCreatedAt(OffsetDateTime.parse("2026-01-02T00:00:00Z"));
        loanRepo.save(b);

        mvc.perform(get("/api/loans/my")
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].principal", is(100.00)));
    }
}
