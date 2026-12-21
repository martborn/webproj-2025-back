package ee.taltech.iti0302.backend.service.support;

import ee.taltech.iti0302.backend.dto.support.*;
import ee.taltech.iti0302.backend.entity.support.SupportMessage;
import ee.taltech.iti0302.backend.entity.support.SupportTicket;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.support.SupportMessageRepository;
import ee.taltech.iti0302.backend.repository.support.SupportTicketRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class SupportService {

    private final SupportTicketRepository ticketRepo;
    private final SupportMessageRepository msgRepo;
    private final UserRepository userRepo;

    private static final String TICKET_NOT_FOUND_MESSAGE = "Ticket not found: ";

    /**
     * Create a new support ticket
     */
    @Transactional
    public SupportTicket openTicket(TicketRequestDTO dto) {
        User user = userRepo.findById(dto.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + dto.getUserId()));

        SupportTicket ticket = new SupportTicket();
        ticket.setUser(user);
        ticket.setSubject(dto.getSubject());
        ticket.setStatus(SupportTicket.Status.OPEN);
        ticket = ticketRepo.save(ticket);

        // Create initial message if provided
        if (dto.getInitialMessage() != null && !dto.getInitialMessage().isBlank()) {
            SupportMessage msg = new SupportMessage();
            msg.setTicket(ticket);
            msg.setSender(user);
            msg.setBody(dto.getInitialMessage());
            msg.setClientMsgId("INITIAL_" + ticket.getId());
            msgRepo.save(msg);
        }

        return ticket;
    }

    /**
     * Get all tickets - ADMIN only
     */
    public List<TicketListItemDTO> getAllTickets(User currentUser) {
        if (!isAdmin(currentUser)) {
            throw new AccessDeniedException("Only admins can view all tickets");
        }

        return ticketRepo.findAll().stream()
                .map(this::toTicketListItem)
                .toList();
    }

    /**
     * Get tickets for specific user - USER sees only their tickets
     */
    public List<TicketListItemDTO> getUserTickets(Long userId, User currentUser) {
        // Users can only see their own tickets, admins can see any
        if (!isAdmin(currentUser) && !currentUser.getId().equals(userId)) {
            throw new AccessDeniedException("You can only view your own tickets");
        }

        return ticketRepo.findByUserId(userId).stream()
                .map(this::toTicketListItem)
                .toList();
    }

    /**
     * Get single ticket details with messages
     */
    public TicketDetailsDTO getTicketDetails(Long ticketId, User currentUser) {
        SupportTicket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException(TICKET_NOT_FOUND_MESSAGE + ticketId));

        // Check access: user owns ticket OR user is admin
        if (!isAdmin(currentUser) && !ticket.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You don't have access to this ticket");
        }

        // Get messages
        List<SupportMessageDTO> messages = msgRepo
                .findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(this::toMessageDTO)
                .toList();

        return new TicketDetailsDTO(
                ticket.getId(),
                ticket.getUser().getId(),
                ticket.getUser().getFullName(),
                ticket.getSubject(),
                ticket.getStatus().name(),
                ticket.getCreatedAt(),
                messages
        );
    }

    /**
     * Post a new message to a ticket
     */
    @Transactional
    public SupportMessageDTO postMessage(SupportMessageSendDTO dto, User currentUser) {
        SupportTicket ticket = ticketRepo.findById(dto.getTicketId())
                .orElseThrow(() -> new IllegalArgumentException(TICKET_NOT_FOUND_MESSAGE + dto.getTicketId()));

        // Check access: user owns ticket OR user is admin
        boolean isTicketOwner = ticket.getUser().getId().equals(currentUser.getId());
        boolean isAdminUser = isAdmin(currentUser);

        if (!isTicketOwner && !isAdminUser) {
            throw new AccessDeniedException("You don't have access to this ticket");
        }

        // Check if ticket is closed
        if (ticket.getStatus() == SupportTicket.Status.CLOSED) {
            throw new IllegalStateException("Cannot send messages to closed ticket");
        }

        // Create message
        SupportMessage msg = new SupportMessage();
        msg.setTicket(ticket);
        msg.setSender(currentUser);
        msg.setBody(dto.getBody());
        msg.setClientMsgId(dto.getClientMsgId());
        msg = msgRepo.save(msg);

        return toMessageDTO(msg);
    }

    /**
     * Close a ticket - only ticket owner or admin
     */
    @Transactional
    public void closeTicket(Long ticketId, User currentUser) {
        SupportTicket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException(TICKET_NOT_FOUND_MESSAGE + ticketId));

        // Check access
        if (!isAdmin(currentUser) && !ticket.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You don't have access to this ticket");
        }

        ticket.setStatus(SupportTicket.Status.CLOSED);
        ticketRepo.save(ticket);
    }

    /**
     * Reopen a ticket - only ticket owner or admin
     */
    @Transactional
    public void reopenTicket(Long ticketId, User currentUser) {
        SupportTicket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException(TICKET_NOT_FOUND_MESSAGE + ticketId));

        // Check access
        if (!isAdmin(currentUser) && !ticket.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You don't have access to this ticket");
        }

        ticket.setStatus(SupportTicket.Status.OPEN);
        ticketRepo.save(ticket);
    }

    // Helper methods

    private boolean isAdmin(User user) {
        return user.getRole() != null &&
                user.getRole().name().equals("ADMIN");
    }

    private TicketListItemDTO toTicketListItem(SupportTicket ticket) {
        // Get last message for preview
        List<SupportMessage> lastMsg = msgRepo.findTop1ByTicketIdOrderByCreatedAtDesc(ticket.getId());
        String lastMessagePreview = lastMsg.isEmpty() ?
                null :
                lastMsg.get(0).getBody().substring(0, Math.min(100, lastMsg.get(0).getBody().length()));

        long unreadCount = 0;

        return new TicketListItemDTO(
                ticket.getId(),
                ticket.getUser().getId(),
                ticket.getUser().getFullName(),
                ticket.getSubject(),
                ticket.getStatus().name(),
                ticket.getCreatedAt(),
                lastMessagePreview,
                unreadCount
        );
    }

    private SupportMessageDTO toMessageDTO(SupportMessage msg) {
        return new SupportMessageDTO(
                msg.getId(),
                msg.getTicket().getId(),
                msg.getSender().getId(),
                msg.getSender().getFullName(),
                msg.getBody(),
                msg.getCreatedAt()
        );
    }
}