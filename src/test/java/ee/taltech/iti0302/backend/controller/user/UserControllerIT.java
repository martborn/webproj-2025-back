package ee.taltech.iti0302.backend.controller.user;

import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.entity.enums.UserRole;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired(required = false) private TransactionRepository txRepo;
    @Autowired(required = false) private InsurancePolicyRepository policyRepo;
    @Autowired(required = false) private LoanRepository loanRepo;
    @Autowired(required = false) private InvestmentRepository investmentRepo;
    @Autowired(required = false) private StartupRepository startupRepo;
    @Autowired private UserRepository userRepo;

    private User alice;

    @BeforeEach
    void setup() {
        if (txRepo != null) txRepo.deleteAll();
        if (policyRepo != null) policyRepo.deleteAll();
        if (loanRepo != null) loanRepo.deleteAll();
        if (investmentRepo != null) investmentRepo.deleteAll();
        if (startupRepo != null) startupRepo.deleteAll();
        userRepo.deleteAll();

        alice = new User();
        alice.setUsername("alice");
        alice.setEmail("alice@example.com");
        alice.setRole(UserRole.USER);
        alice.setPassword("{noop}pw"); // not used here
        alice.setAccountNumber("EE1234567890123456");
        alice.setAccount(new BigDecimal("1000.00"));
        alice = userRepo.save(alice);
    }

    @Test
    void get_all_users_returns_200() throws Exception {
        mvc.perform(get("/api/users")
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void get_user_by_id_returns_200() throws Exception {
        mvc.perform(get("/api/users/" + alice.getId())
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(alice.getId()))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.password").doesNotExist()); // WRITE_ONLY
    }

    @Test
    void me_without_auth_returns_403() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    void me_with_auth_returns_200_and_current_user() throws Exception {
        mvc.perform(get("/api/users/me")
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
