package ee.taltech.iti0302.backend.controller.dashboard;

import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.insurance.InsurancePolicyRepository;
import ee.taltech.iti0302.backend.repository.investment.InvestmentRepository;
import ee.taltech.iti0302.backend.repository.loan.LoanRepository;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
import ee.taltech.iti0302.backend.repository.transaction.TransactionRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.*;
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
class DashboardControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired private DashboardController controller;

    // cleanup order: child tables first (important when running whole suite)
    @Autowired(required = false) private TransactionRepository txRepo;
    @Autowired(required = false) private InsurancePolicyRepository policyRepo;
    @Autowired(required = false) private LoanRepository loanRepo;
    @Autowired(required = false) private InvestmentRepository investmentRepo;
    @Autowired(required = false) private StartupRepository startupRepo;
    @Autowired private UserRepository userRepo;

    @BeforeEach
    void setup() {
        if (txRepo != null) txRepo.deleteAll();
        if (policyRepo != null) policyRepo.deleteAll();
        if (loanRepo != null) loanRepo.deleteAll();
        if (investmentRepo != null) investmentRepo.deleteAll();
        if (startupRepo != null) startupRepo.deleteAll();
        userRepo.deleteAll();

        // seed one user so userRepository.count() is stable
        User alice = new User();
        alice.setUsername("alice");
        alice.setEmail("alice@taltech.ee");
        alice.setPassword("pw");
        alice.setFullName("Alice A");
        alice.setAccountNumber("EE111");
        alice.setAccount(new BigDecimal("1000.00"));
        userRepo.save(alice);
    }

    @AfterEach
    void tearDown() {
        // IMPORTANT: stop scheduler thread so tests don't leak background threads
        controller.cleanup();
    }

    @Test
    void stats_returns_200_and_json_fields() throws Exception {
        mvc.perform(get("/api/dashboard/stats")
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))

                .andExpect(jsonPath("$.stockPrice").exists())
                .andExpect(jsonPath("$.stockChangePercent").exists())
                .andExpect(jsonPath("$.totalValue").isNumber())
                .andExpect(jsonPath("$.valueChangePercent").exists())

                .andExpect(jsonPath("$.totalUsers", is(1)))
                .andExpect(jsonPath("$.usersChange").isNumber())

                .andExpect(jsonPath("$.totalCompanies").isNumber())
                .andExpect(jsonPath("$.companiesChange").isNumber())
                .andExpect(jsonPath("$.totalEmployees").isNumber())
                .andExpect(jsonPath("$.employeesChange").isNumber())

                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void health_returns_200_and_contains_active_connections() throws Exception {
        mvc.perform(get("/api/dashboard/health")
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Active connections:")));
    }

    @Test
    void stream_returns_200_textEventStream_and_contains_dashboard_update_event() throws Exception {
        var result = mvc.perform(get("/api/dashboard/stream")
                        .with(user("alice"))
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andReturn();

        String body = result.getResponse().getContentAsString();

        // Initial payload is sent immediately in sendInitialData()
        // SSE format will contain the event name and JSON string
        Assertions.assertTrue(body.contains("dashboard-update"));
        Assertions.assertTrue(body.contains("\"totalUsers\":1"));
    }
}
