package ee.taltech.iti0302.backend.controller.insurance;

import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.entity.insurance.InsurancePolicy;
import ee.taltech.iti0302.backend.entity.insurance.PolicyStatus;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.insurance.InsurancePolicyRepository;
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
import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InsuranceControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired private UserRepository userRepo;
    @Autowired private InsurancePolicyRepository policyRepo;

    // If your DB has FK constraints involving transactions -> users, it helps to clear tx first.
    @Autowired(required = false)
    private TransactionRepository txRepo;

    @BeforeEach
    void setup() {
        if (txRepo != null) txRepo.deleteAll();
        policyRepo.deleteAll();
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

    // POST /api/insurance/policies
    @Test
    void create_policy_returns_201() throws Exception {
        String body = """
        {
          "productCode": "ACCIDENT",
          "coverageAmount": 10000.00,
          "startDate": "2026-01-01T00:00:00Z"
        }
        """;

        mvc.perform(post("/api/insurance/policies")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.provider", is("ACCIDENT")))
                .andExpect(jsonPath("$.premium", is(50.00)))
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    // GET /api/insurance/policies
    @Test
    void list_policies_returns_200() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();

        InsurancePolicy p = new InsurancePolicy();
        p.setUser(alice);
        p.setProvider("TRAVEL");
        p.setPolicyNumber("ALICEPOLICY000000");
        p.setPremium(new BigDecimal("3.00"));
        p.setCoverageAmount(new BigDecimal("1000.00"));
        p.setStartDate(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        p.setEndDate(OffsetDateTime.parse("2027-01-01T00:00:00Z"));
        p.setStatus(PolicyStatus.ACTIVE);
        policyRepo.save(p);

        mvc.perform(get("/api/insurance/policies")
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].policyNumber", is("ALICEPOLICY000000")));
    }

    @Test
    void getOne_policy_returns_200() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();

        InsurancePolicy p = new InsurancePolicy();
        p.setUser(alice);
        p.setProvider("DEVICE");
        p.setPolicyNumber("ALICEGETONE000000");
        p.setPremium(new BigDecimal("10.00"));
        p.setCoverageAmount(new BigDecimal("1000.00"));
        p.setStartDate(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        p.setEndDate(OffsetDateTime.parse("2027-01-01T00:00:00Z"));
        p.setStatus(PolicyStatus.ACTIVE);
        p = policyRepo.save(p);

        mvc.perform(get("/api/insurance/policies/{id}", p.getId())
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(p.getId().intValue())))
                .andExpect(jsonPath("$.provider", is("DEVICE")));
    }

    // POST /api/insurance/policies/{id}/cancel
    @Test
    void cancel_policy_returns_201() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();

        InsurancePolicy p = new InsurancePolicy();
        p.setUser(alice);
        p.setProvider("ACCIDENT");
        p.setPolicyNumber("ALICECANCEL000000");
        p.setPremium(new BigDecimal("5.00"));
        p.setCoverageAmount(new BigDecimal("1000.00"));
        p.setStartDate(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        p.setEndDate(OffsetDateTime.parse("2027-01-01T00:00:00Z"));
        p.setStatus(PolicyStatus.ACTIVE);
        p = policyRepo.save(p);

        mvc.perform(post("/api/insurance/policies/{id}/cancel", p.getId())
                        .with(user("alice")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("CANCELLED")));
    }
}
