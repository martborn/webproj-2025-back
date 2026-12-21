package ee.taltech.iti0302.backend.controller.transaction;

import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.entity.enums.TransactionStatus;
import ee.taltech.iti0302.backend.entity.transaction.Transaction;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.insurance.InsurancePolicyRepository;
import ee.taltech.iti0302.backend.repository.investment.InvestmentRepository;
import ee.taltech.iti0302.backend.repository.loan.LoanRepository;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
import ee.taltech.iti0302.backend.repository.transaction.TransactionRepository;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TransactionControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired(required = false) private LoanRepository loanRepo;
    @Autowired(required = false) private InvestmentRepository investmentRepo;
    @Autowired(required = false) private StartupRepository startupRepo;
    @Autowired(required = false) private InsurancePolicyRepository policyRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private TransactionRepository txRepo;

    @BeforeEach
    void setup() {
        txRepo.deleteAll();
        if (policyRepo != null) policyRepo.deleteAll();
        if (loanRepo != null) loanRepo.deleteAll();
        if (investmentRepo != null) investmentRepo.deleteAll();
        if (startupRepo != null) startupRepo.deleteAll();
        userRepo.deleteAll();

        User alice = new User();
        alice.setUsername("alice");
        alice.setEmail("alice@taltech.ee");
        alice.setPassword("pw");
        alice.setFullName("Alice A");
        alice.setAccountNumber("EE111");
        alice.setAccount(new BigDecimal("100.00"));
        userRepo.save(alice);

        User bob = new User();
        bob.setUsername("bob");
        bob.setEmail("bob@taltech.ee");
        bob.setPassword("pw");
        bob.setFullName("Bob B");
        bob.setAccountNumber("EE222");
        bob.setAccount(new BigDecimal("10.00"));
        userRepo.save(bob);
    }

    // POST /api/transactions
    @Test
    void create_transaction_returns_201() throws Exception {
        String body = """
        {
          "senderAccount": "EE111",
          "recipientAccount": "EE222",
          "amount": 12.34,
          "description": "Lunch"
        }
        """;

        mvc.perform(post("/api/transactions")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.amount", is(12.34)))
                .andExpect(jsonPath("$.status", is("COMPLETED")));
    }

    // GET /api/transactions?account=...
    @Test
    void list_transactions_returns_200() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();
        User bob = userRepo.findByUsername("bob").orElseThrow();

        Transaction tx = new Transaction();
        tx.setSender(alice);
        tx.setRecipient(bob);
        tx.setAmount(new BigDecimal("5.00"));
        tx.setDescription("Test");
        tx.setStatus(TransactionStatus.COMPLETED);
        txRepo.save(tx);

        mvc.perform(get("/api/transactions")
                        .with(user("alice"))
                        .queryParam("account", "EE111"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", not(empty())));
    }

    // GET /api/transactions/summary
    @Test
    void summary_returns_200() throws Exception {
        mvc.perform(get("/api/transactions/summary")
                        .with(user("alice"))
                        .queryParam("from", "2025-01-01T00:00:00Z")
                        .queryParam("to", "2027-01-01T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    // GET /api/transactions/contacts
    @Test
    void contacts_returns_200() throws Exception {
        // Create at least one tx so there is a contact
        User alice = userRepo.findByUsername("alice").orElseThrow();
        User bob = userRepo.findByUsername("bob").orElseThrow();

        Transaction tx = new Transaction();
        tx.setSender(alice);
        tx.setRecipient(bob);
        tx.setAmount(new BigDecimal("1.00"));
        tx.setDescription("Ping");
        tx.setStatus(TransactionStatus.COMPLETED);
        txRepo.save(tx);

        mvc.perform(get("/api/transactions/contacts")
                        .with(user("alice"))
                        .queryParam("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }
}
