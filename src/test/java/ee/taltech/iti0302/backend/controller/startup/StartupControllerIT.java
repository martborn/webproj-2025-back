package ee.taltech.iti0302.backend.controller.startup;

import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.entity.startup.Startup;
import ee.taltech.iti0302.backend.repository.insurance.InsurancePolicyRepository;
import ee.taltech.iti0302.backend.repository.investment.InvestmentRepository;
import ee.taltech.iti0302.backend.repository.loan.LoanRepository;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
import ee.taltech.iti0302.backend.repository.transaction.TransactionRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.apache.commons.text.TextStringBuilder;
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
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StartupControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired(required = false)
    private LoanRepository loanRepo;
    @Autowired(required = false)
    private TransactionRepository txRepo;
    @Autowired(required = false)
    private InsurancePolicyRepository policyRepo;
    @Autowired private StartupRepository startupRepo;
    @Autowired private InvestmentRepository investmentRepo;

    // You likely have security requiring user -> keep same pattern as other ITs
    @Autowired(required = false)
    private UserRepository userRepo;

    @BeforeEach
    void setup() {
        if (txRepo != null) txRepo.deleteAll();
        if (policyRepo != null) policyRepo.deleteAll();
        if (loanRepo != null) loanRepo.deleteAll();
        investmentRepo.deleteAll();   // depends on startup + users
        startupRepo.deleteAll();
        userRepo.deleteAll();

        Startup s = new Startup();
        s.setName("Alpha");
        s.setIndustry("FinTech");
        s.setStage("SEED");
        s.setShortDescription("Alpha desc");
        s.setLogoUrl("https://img/alpha.png");
        s.setValuation(new BigDecimal("1000000.00"));
        s.setRaised(new BigDecimal("123.45"));
        s.setMinTicket(new BigDecimal("10.00"));
        s.setMaxTicket(new BigDecimal("500.00"));
        startupRepo.save(s);
    }

    @Test
    void list_startups_returns_200_page_structure() throws Exception {
        mvc.perform(get("/api/startups")
                        .with(user("alice"))
                        .queryParam("page", "0")
                        .queryParam("size", "10"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name", is("Alpha")))
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

    @Test
    void list_startups_with_filters_returns_200() throws Exception {
        mvc.perform(get("/api/startups")
                        .with(user("alice"))
                        .queryParam("stage", "SEED")
                        .queryParam("industry", "FinTech")
                        .queryParam("search", "Alp")
                        .queryParam("page", "0")
                        .queryParam("size", "10"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].industry", is("FinTech")));
    }

    @Test
    void getOne_existing_returns_200() throws Exception {
        Startup s = startupRepo.findAll().get(0);

        mvc.perform(get("/api/startups/{id}", s.getId())
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(s.getId().intValue())))
                .andExpect(jsonPath("$.name", is("Alpha")));
    }

    @Test
    void getOne_missing_returns_404() throws Exception {
        mvc.perform(get("/api/startups/{id}", 999999L)
                        .with(user("alice")))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_returns_201_and_defaults_raised_to_zero_when_missing() throws Exception {
        String body = """
        {
          "name": "Beta",
          "industry": "Health",
          "stage": "PRE_SEED",
          "valuation": 500000.00,
          "minTicket": 25.00,
          "maxTicket": 250.00,
          "logoUrl": "https://img/beta.png",
          "shortDescription": "Beta desc"
        }
        """;

        mvc.perform(post("/api/startups")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/startups/")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name", is("Beta")))
                .andExpect(jsonPath("$.raised", is(0)))
                .andExpect(jsonPath("$.minTicket", is(25.00)))
                .andExpect(jsonPath("$.maxTicket", is(250.00)));

        // sanity check in DB
        assertEquals(2, startupRepo.count());
        Startup created = startupRepo.findAll()
                .stream().filter(x -> "Beta".equals(x.getName()))
                .findFirst().orElseThrow();
        assertEquals(new BigDecimal("0.00"), created.getRaised());
    }

    @Test
    void create_invalid_min_gt_max_returns_400() throws Exception {
        String body = """
        {
          "name": "Gamma",
          "valuation": 1.00,
          "minTicket": 100.00,
          "maxTicket": 10.00
        }
        """;

        mvc.perform(post("/api/startups")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}
