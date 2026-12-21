package ee.taltech.iti0302.backend.controller.investment;

import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.entity.investment.Investment;
import ee.taltech.iti0302.backend.entity.startup.Startup;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.investment.InvestmentRepository;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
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
import java.time.Instant;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InvestmentControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired private UserRepository userRepo;
    @Autowired private StartupRepository startupRepo;
    @Autowired private InvestmentRepository investmentRepo;

    @BeforeEach
    void setup() {
        investmentRepo.deleteAll();
        startupRepo.deleteAll();
        userRepo.deleteAll();

        User alice = new User();
        alice.setUsername("alice");
        alice.setEmail("alice@taltech.ee");
        alice.setPassword("pw");
        alice.setFullName("Alice A");
        alice.setAccountNumber("EE111");
        alice.setAccount(new BigDecimal("1000.00"));
        userRepo.save(alice);

        Startup s = new Startup();
        s.setName("TestStartup");
        s.setMinTicket(new BigDecimal("10.00"));
        s.setMaxTicket(new BigDecimal("500.00"));
        s.setRaised(new BigDecimal("0.00"));
        startupRepo.save(s);
    }

    @Test
    void invest_returns_201_and_updates_balances() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();
        Startup s = startupRepo.findAll().stream().findFirst().orElseThrow();

        String body = """
        {
          "userId": %d,
          "startupId": %d,
          "amount": 100.00
        }
        """.formatted(alice.getId(), s.getId());

        mvc.perform(post("/api/investments")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/investments/")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.investmentId").isNumber())
                .andExpect(jsonPath("$.userId", is(alice.getId().intValue())))
                .andExpect(jsonPath("$.startupId", is(s.getId().intValue())))
                .andExpect(jsonPath("$.amount", is(100.00)))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.userNewBalance", is(900.00)))
                .andExpect(jsonPath("$.startupNewRaised", is(100.00)));


        // DB sanity checks using JUnit (your style)
        User aliceAfter = userRepo.findById(alice.getId()).orElseThrow();
        Startup sAfter = startupRepo.findById(s.getId()).orElseThrow();

        assertEquals(new BigDecimal("900.00"), aliceAfter.getAccount());
        assertEquals(new BigDecimal("100.00"), sAfter.getRaised());
    }

    @Test
    void list_returns_200_page_structure() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();
        Startup s = startupRepo.findAll().stream().findFirst().orElseThrow();

        Investment inv = new Investment(alice, s, new BigDecimal("50.00"), Instant.now());
        investmentRepo.save(inv);

        mvc.perform(get("/api/investments")
                        .with(user("alice"))
                        .queryParam("userId", alice.getId().toString())
                        .queryParam("startupId", s.getId().toString())
                        .queryParam("page", "0")
                        .queryParam("size", "10"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].userId", is(alice.getId().intValue())))
                .andExpect(jsonPath("$.content[0].startupId", is(s.getId().intValue())))
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

    @Test
    void delete_existing_returns_204() throws Exception {
        User alice = userRepo.findByUsername("alice").orElseThrow();
        Startup s = startupRepo.findAll().stream().findFirst().orElseThrow();

        Investment inv = new Investment(alice, s, new BigDecimal("20.00"), Instant.now());
        inv = investmentRepo.save(inv);

        mvc.perform(delete("/api/investments/{id}", inv.getId())
                        .with(user("alice")))
                .andExpect(status().isNoContent());

        assertFalse(investmentRepo.existsById(inv.getId()));
    }

    @Test
    void delete_missing_returns_404() throws Exception {
        mvc.perform(delete("/api/investments/{id}", 999999L)
                        .with(user("alice")))
                .andExpect(status().isNotFound());
    }
}
