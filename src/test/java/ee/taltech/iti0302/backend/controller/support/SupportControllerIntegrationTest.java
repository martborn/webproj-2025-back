package ee.taltech.iti0302.backend.controller.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import ee.taltech.iti0302.backend.AbstractIntegrationTest;
import ee.taltech.iti0302.backend.dto.support.TicketRequestDTO;
import ee.taltech.iti0302.backend.entity.enums.UserRole;
import ee.taltech.iti0302.backend.entity.support.SupportMessage;
import ee.taltech.iti0302.backend.entity.support.SupportTicket;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.support.SupportMessageRepository;
import ee.taltech.iti0302.backend.repository.support.SupportTicketRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SupportControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SupportTicketRepository ticketRepository;

    @Autowired
    private SupportMessageRepository messageRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String regularUserToken;
    private String adminUserToken;
    private User regularUser;
    private User adminUser;

    @BeforeEach
    void setUp() throws Exception {
        // Clean database
        messageRepository.deleteAll();
        ticketRepository.deleteAll();

        // Create test users with encoded passwords
        regularUser = userRepository.findByUsername("testuser")
                .orElseGet(() -> {
                    User user = new User();
                    user.setUsername("testuser");
                    user.setFullName("Test User");
                    user.setEmail("test@example.com");
                    user.setRole(UserRole.USER);
                    user.setPassword(passwordEncoder.encode("password123"));
                    user.setAccount(BigDecimal.ZERO);
                    user.setAccountNumber("TEST001");
                    return userRepository.save(user);
                });

        adminUser = userRepository.findByUsername("adminuser")
                .orElseGet(() -> {
                    User user = new User();
                    user.setUsername("adminuser");
                    user.setFullName("Admin User");
                    user.setEmail("admin@example.com");
                    user.setRole(UserRole.ADMIN);
                    user.setPassword(passwordEncoder.encode("admin123"));
                    user.setAccount(BigDecimal.ZERO);
                    user.setAccountNumber("TEST002");
                    return userRepository.save(user);
                });

        // Get JWT tokens by calling the login endpoint
        regularUserToken = loginAndGetToken("testuser", "password123");
        adminUserToken = loginAndGetToken("adminuser", "admin123");
    }

    /**
     * Helper method to login and extract JWT token
     * Calls POST /api/public/login and extracts token from response
     */
    private String loginAndGetToken(String username, String password) throws Exception {
        String loginRequest = objectMapper.writeValueAsString(
                new LoginRequest(username, password)
        );

        String response = mockMvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Extract token from response
        return objectMapper.readTree(response).get("token").asText();
    }

    // ========== POST /api/support/ticket ==========

    @Test
    void createTicket_AsRegularUser_Success() throws Exception {
        // Given
        TicketRequestDTO dto = new TicketRequestDTO();
        dto.setUserId(regularUser.getId());
        dto.setSubject("Need help with password");
        dto.setInitial("I can't reset my password");

        // When & Then
        mockMvc.perform(post("/api/support/ticket")
                        .header("Authorization", "Bearer " + regularUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").isNumber())
                .andExpect(jsonPath("$.ticketId").value(greaterThan(0)));
    }

    @Test
    void createTicket_WithoutAuth_Returns403() throws Exception {
        // Given
        TicketRequestDTO dto = new TicketRequestDTO();
        dto.setSubject("Test");

        // When & Then
        mockMvc.perform(post("/api/support/ticket")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createTicket_WithoutSubject_Returns400() throws Exception {
        // Given
        TicketRequestDTO dto = new TicketRequestDTO();
        dto.setUserId(regularUser.getId());
        // Missing subject

        // When & Then
        mockMvc.perform(post("/api/support/ticket")
                        .header("Authorization", "Bearer " + regularUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    // ========== GET /api/support/tickets ==========

    @Test
    void getAllTickets_AsAdmin_Success() throws Exception {
        // Given - Create some tickets
        createTestTicket(regularUser, "Ticket 1");
        createTestTicket(adminUser, "Ticket 2");

        // When & Then
        mockMvc.perform(get("/api/support/tickets")
                        .header("Authorization", "Bearer " + adminUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    void getAllTickets_AsRegularUser_Returns403() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/support/tickets")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isForbidden());
    }

    // ========== GET /api/support/tickets/my ==========

    @Test
    void getMyTickets_AsRegularUser_Success() throws Exception {
        // Given
        createTestTicket(regularUser, "My Ticket");
        createTestTicket(adminUser, "Admin Ticket");

        // When & Then
        mockMvc.perform(get("/api/support/tickets/my")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].subject", hasItem("My Ticket")))
                .andExpect(jsonPath("$[*].subject", not(hasItem("Admin Ticket"))));
    }

    @Test
    void getMyTickets_WithoutAuth_Returns403() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/support/tickets/my"))
                .andExpect(status().isForbidden());
    }

    // ========== GET /api/support/tickets/user/{userId} ==========

    @Test
    void getUserTickets_OwnTickets_Success() throws Exception {
        // Given
        createTestTicket(regularUser, "User Ticket");

        // When & Then
        mockMvc.perform(get("/api/support/tickets/user/" + regularUser.getId())
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void getUserTickets_OtherUserTickets_AsRegularUser_Returns403() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/support/tickets/user/" + adminUser.getId())
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getUserTickets_OtherUserTickets_AsAdmin_Success() throws Exception {
        // Given
        createTestTicket(regularUser, "User Ticket");

        // When & Then
        mockMvc.perform(get("/api/support/tickets/user/" + regularUser.getId())
                        .header("Authorization", "Bearer " + adminUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    // ========== GET /api/support/tickets/{ticketId} ==========

    @Test
    void getTicketDetails_AsOwner_Success() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(regularUser, "Test Ticket");

        // When & Then
        mockMvc.perform(get("/api/support/tickets/" + ticket.getId())
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId()))
                .andExpect(jsonPath("$.subject").value("Test Ticket"))
                .andExpect(jsonPath("$.messages").isArray());
    }

    @Test
    void getTicketDetails_AsAdmin_Success() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(regularUser, "Test Ticket");

        // When & Then
        mockMvc.perform(get("/api/support/tickets/" + ticket.getId())
                        .header("Authorization", "Bearer " + adminUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId()));
    }

    @Test
    void getTicketDetails_AsOtherUser_Returns403() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(adminUser, "Admin Ticket");

        // When & Then
        mockMvc.perform(get("/api/support/tickets/" + ticket.getId())
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getTicketDetails_NonExistentTicket_Returns400() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/support/tickets/99999")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isBadRequest());
    }

    // ========== POST /api/support/tickets/{ticketId}/close ==========

    @Test
    void closeTicket_AsOwner_Success() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(regularUser, "Ticket to close");

        // When & Then
        mockMvc.perform(post("/api/support/tickets/" + ticket.getId() + "/close")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk());

        // Verify
        SupportTicket closedTicket = ticketRepository.findById(ticket.getId()).orElseThrow();
        assert closedTicket.getStatus() == SupportTicket.Status.CLOSED;
    }

    @Test
    void closeTicket_AsAdmin_Success() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(regularUser, "Ticket to close");

        // When & Then
        mockMvc.perform(post("/api/support/tickets/" + ticket.getId() + "/close")
                        .header("Authorization", "Bearer " + adminUserToken))
                .andExpect(status().isOk());
    }

    @Test
    void closeTicket_AsOtherUser_Returns403() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(adminUser, "Admin Ticket");

        // When & Then
        mockMvc.perform(post("/api/support/tickets/" + ticket.getId() + "/close")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isForbidden());
    }

    // ========== POST /api/support/tickets/{ticketId}/reopen ==========

    @Test
    void reopenTicket_AsOwner_Success() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(regularUser, "Closed ticket");
        ticket.setStatus(SupportTicket.Status.CLOSED);
        ticketRepository.save(ticket);

        // When & Then
        mockMvc.perform(post("/api/support/tickets/" + ticket.getId() + "/reopen")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk());

        // Verify
        SupportTicket reopenedTicket = ticketRepository.findById(ticket.getId()).orElseThrow();
        assert reopenedTicket.getStatus() == SupportTicket.Status.OPEN;
    }

    @Test
    void reopenTicket_AsAdmin_Success() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(regularUser, "Closed ticket");
        ticket.setStatus(SupportTicket.Status.CLOSED);
        ticketRepository.save(ticket);

        // When & Then
        mockMvc.perform(post("/api/support/tickets/" + ticket.getId() + "/reopen")
                        .header("Authorization", "Bearer " + adminUserToken))
                .andExpect(status().isOk());
    }

    @Test
    void reopenTicket_AsOtherUser_Returns403() throws Exception {
        // Given
        SupportTicket ticket = createTestTicket(adminUser, "Admin Ticket");

        // When & Then
        mockMvc.perform(post("/api/support/tickets/" + ticket.getId() + "/reopen")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isForbidden());
    }

    // ========== Complex Scenarios ==========

    @Test
    void completeFlow_CreateTicketAndAddMessages() throws Exception {
        // 1. Create ticket
        TicketRequestDTO dto = new TicketRequestDTO();
        dto.setUserId(regularUser.getId());
        dto.setSubject("Complete flow test");
        dto.setInitial("Initial message");

        String response = mockMvc.perform(post("/api/support/ticket")
                        .header("Authorization", "Bearer " + regularUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long ticketId = objectMapper.readTree(response).get("ticketId").asLong();

        // 2. Get ticket details
        mockMvc.perform(get("/api/support/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages", hasSize(1)))
                .andExpect(jsonPath("$.messages[0].body").value("Initial message"));

        // 3. Close ticket
        mockMvc.perform(post("/api/support/tickets/" + ticketId + "/close")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk());

        // 4. Reopen ticket
        mockMvc.perform(post("/api/support/tickets/" + ticketId + "/reopen")
                        .header("Authorization", "Bearer " + regularUserToken))
                .andExpect(status().isOk());
    }

    // ========== Helper Methods ==========

    private SupportTicket createTestTicket(User user, String subject) {
        SupportTicket ticket = new SupportTicket();
        ticket.setUser(user);
        ticket.setSubject(subject);
        ticket.setStatus(SupportTicket.Status.OPEN);
        return ticketRepository.save(ticket);
    }

    /**
     * Simple DTO for login request
     */
    private static class LoginRequest {
        public String username;
        public String password;

        public LoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }
}