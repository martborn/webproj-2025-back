package ee.taltech.iti0302.backend.controller.support;

import ee.taltech.iti0302.backend.dto.support.*;
import ee.taltech.iti0302.backend.entity.support.SupportTicket;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import ee.taltech.iti0302.backend.service.support.SupportService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for Support Tickets
 *
 * COMPLETE Endpoints:
 * POST   /api/support/ticket              - Create new ticket
 * GET    /api/support/tickets             - Get all tickets (ADMIN only)
 * GET    /api/support/tickets/my          - Get current user's tickets
 * GET    /api/support/tickets/user/{id}   - Get specific user's tickets
 * GET    /api/support/tickets/{id}        - Get ticket details with messages
 * POST   /api/support/tickets/{id}/close  - Close ticket
 * POST   /api/support/tickets/{id}/reopen - Reopen ticket
 */
@RestController
@RequestMapping("/api/support")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
@AllArgsConstructor
public class SupportController {

    private final SupportService service;
    private final UserRepository userRepository;

    /**
     * Create a new support ticket
     * Anyone can create a ticket
     */
    @PostMapping("/ticket")
    public ResponseEntity<TicketResponseDTO> createTicket(
            @Valid @RequestBody TicketRequestDTO dto,
            Authentication auth) {

        // Get authenticated user
        User currentUser = getUserFromAuth(auth);

        // Override userId with authenticated user's ID for security
        dto.setUserId(currentUser.getId());

        SupportTicket ticket = service.openTicket(dto);
        return ResponseEntity.ok(new TicketResponseDTO(ticket.getId()));
    }

    /**
     * Get all tickets - ADMIN only
     * Returns all tickets from all users
     */
    @GetMapping("/tickets")
    public ResponseEntity<List<TicketListItemDTO>> getAllTickets(Authentication auth) {
        User currentUser = getUserFromAuth(auth);
        List<TicketListItemDTO> tickets = service.getAllTickets(currentUser);
        return ResponseEntity.ok(tickets);
    }

    /**
     * Get current user's tickets
     * Returns only tickets created by the authenticated user
     */
    @GetMapping("/tickets/my")
    public ResponseEntity<List<TicketListItemDTO>> getMyTickets(Authentication auth) {
        User currentUser = getUserFromAuth(auth);
        List<TicketListItemDTO> tickets = service.getUserTickets(currentUser.getId(), currentUser);
        return ResponseEntity.ok(tickets);
    }

    /**
     * Get specific user's tickets (ADMIN can get any user's tickets)
     * Regular users can only get their own tickets
     */
    @GetMapping("/tickets/user/{userId}")
    public ResponseEntity<List<TicketListItemDTO>> getUserTickets(
            @PathVariable Long userId,
            Authentication auth) {

        User currentUser = getUserFromAuth(auth);
        List<TicketListItemDTO> tickets = service.getUserTickets(userId, currentUser);
        return ResponseEntity.ok(tickets);
    }

    /**
     * Get ticket details with all messages
     * User must own the ticket or be an admin
     */
    @GetMapping("/tickets/{ticketId}")
    public ResponseEntity<TicketDetailsDTO> getTicketDetails(
            @PathVariable Long ticketId,
            Authentication auth) {

        User currentUser = getUserFromAuth(auth);
        TicketDetailsDTO details = service.getTicketDetails(ticketId, currentUser);
        return ResponseEntity.ok(details);
    }

    /**
     * Close a ticket
     * User must own the ticket or be an admin
     */
    @PostMapping("/tickets/{ticketId}/close")
    public ResponseEntity<Void> closeTicket(
            @PathVariable Long ticketId,
            Authentication auth) {

        User currentUser = getUserFromAuth(auth);
        service.closeTicket(ticketId, currentUser);
        return ResponseEntity.ok().build();
    }

    /**
     * Reopen a ticket
     * User must own the ticket or be an admin
     */
    @PostMapping("/tickets/{ticketId}/reopen")
    public ResponseEntity<Void> reopenTicket(
            @PathVariable Long ticketId,
            Authentication auth) {

        User currentUser = getUserFromAuth(auth);
        service.reopenTicket(ticketId, currentUser);
        return ResponseEntity.ok().build();
    }

    /**
     * Helper method to get User from Authentication
     * Handles both cases: User object or username string
     */
    private User getUserFromAuth(Authentication auth) {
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