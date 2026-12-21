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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired(required = false) private TransactionRepository txRepo;
    @Autowired(required = false) private InsurancePolicyRepository policyRepo;
    @Autowired(required = false) private LoanRepository loanRepo;
    @Autowired(required = false) private InvestmentRepository investmentRepo;
    @Autowired(required = false) private StartupRepository startupRepo;

    @Autowired private UserRepository userRepo;
    @Autowired private BCryptPasswordEncoder encoder;

    @BeforeEach
    void setup() {
        if (txRepo != null) txRepo.deleteAll();
        if (policyRepo != null) policyRepo.deleteAll();
        if (loanRepo != null) loanRepo.deleteAll();
        if (investmentRepo != null) investmentRepo.deleteAll();
        if (startupRepo != null) startupRepo.deleteAll();
        userRepo.deleteAll();
    }

    @Test
    void create_user_returns_201_and_does_not_expose_password() throws Exception {
        String body = """
            {
              "username": "bob",
              "email": "bob@example.com",
              "password": "password123",
              "fullName": "Bob B"
            }
            """;

        mvc.perform(post("/api/public/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/users")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.username").value("bob"))
                .andExpect(jsonPath("$.email").value("bob@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist()) // WRITE_ONLY
                .andExpect(jsonPath("$.account").exists())
                .andExpect(jsonPath("$.accountNumber").exists());
    }

    @Test
    void login_success_returns_200_and_token() throws Exception {
        // seed a user with bcrypt password
        User u = new User();
        u.setUsername("alice");
        u.setEmail("alice@example.com");
        u.setRole(UserRole.USER);
        u.setPassword(encoder.encode("password123"));
        u.setAccountNumber("EE1234567890123456");
        u.setAccount(new BigDecimal("1000.00"));
        userRepo.save(u);

        String body = """
            { "username": "alice", "password": "password123" }
            """;

        mvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.token", allOf(notNullValue(), not(emptyString()))));
    }

    @Test
    void login_wrong_password_returns_400() throws Exception {
        User u = new User();
        u.setUsername("alice");
        u.setEmail("alice@example.com");
        u.setRole(UserRole.USER);
        u.setPassword(encoder.encode("password123"));
        u.setAccountNumber("EE1234567890123456");
        userRepo.save(u);

        String body = """
            { "username": "alice", "password": "wrong" }
            """;

        mvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_user_not_found_returns_400_in_current_controller() throws Exception {
        String body = """
            { "username": "missing", "password": "pw" }
            """;

        mvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}
