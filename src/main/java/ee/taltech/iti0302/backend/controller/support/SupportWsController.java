package ee.taltech.iti0302.backend.controller.support;

import ee.taltech.iti0302.backend.dto.support.SupportMessageDTO;
import ee.taltech.iti0302.backend.dto.support.SupportMessageSendDTO;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import ee.taltech.iti0302.backend.service.support.SupportService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

/**
 * WebSocket Controller for real-time chat
 *
 * Client sends to: /app/support.send
 * Client subscribes to: /topic/support.{ticketId}
 *
 * Flow:
 * 1. Client connects via WebSocket (JWT in header)
 * 2. Client subscribes to /topic/support.{ticketId}
 * 3. Client sends message to /app/support.send
 * 4. Server saves message and broadcasts to all subscribers
 * 5. All connected clients receive the message in real-time
 */
@Controller
@AllArgsConstructor
@Slf4j
public class SupportWsController {

    private final SupportService supportService;
    private final SimpMessagingTemplate messaging;
    private final UserRepository userRepository;

    /**
     * Handle incoming chat messages via WebSocket
     *
     * Client sends to: /app/support.send
     * Server broadcasts to: /topic/support.{ticketId}
     *
     * @param dto Message data
     * @param auth Spring Security authentication (from JWT)
     */
    @MessageMapping("/support.send")
    public void sendMessage(@Valid SupportMessageSendDTO dto, Authentication auth) {
        try {
            // Get authenticated user
            User currentUser = getUserFromAuth(auth);

            log.info("WebSocket message from user {} (ID: {}) for ticket {}",
                    currentUser.getUsername(), currentUser.getId(), dto.getTicketId());

            // Save message to database (includes permission checks)
            SupportMessageDTO saved = supportService.postMessage(dto, currentUser);

            // Broadcast to all subscribers of this ticket
            String destination = "/topic/support." + saved.getTicketId();
            messaging.convertAndSend(destination, saved);

            log.info("Broadcasted message {} to {}", saved.getId(), destination);

        } catch (Exception e) {
            log.error("Error handling WebSocket message: {}", e.getMessage(), e);
        }
    }

    /**
     * Helper method to get User from Authentication
     * Handles both cases: User object or username string
     */
    private User getUserFromAuth(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            throw new IllegalStateException("No authentication found");
        }

        Object principal = auth.getPrincipal();

        if (principal instanceof User user) {
            return user;
        }

        if (principal instanceof String username) {
            return userRepository.findByUsername(username)
                    .orElseThrow(() -> new IllegalStateException("User not found: " + username));
        }

        throw new IllegalStateException("Unknown principal type: " + principal.getClass());
    }
}