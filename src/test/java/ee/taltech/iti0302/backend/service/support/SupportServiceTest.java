package ee.taltech.iti0302.backend.service.support;

import ee.taltech.iti0302.backend.dto.support.*;
import ee.taltech.iti0302.backend.entity.enums.UserRole;
import ee.taltech.iti0302.backend.entity.support.SupportMessage;
import ee.taltech.iti0302.backend.entity.support.SupportTicket;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.support.SupportMessageRepository;
import ee.taltech.iti0302.backend.repository.support.SupportTicketRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for SupportService
 * Uses Mockito to mock repository dependencies
 * Tests all business logic, authorization, and edge cases
 */
@ExtendWith(MockitoExtension.class)
class SupportServiceTest {

    @Mock
    private SupportTicketRepository ticketRepo;

    @Mock
    private SupportMessageRepository msgRepo;

    @Mock
    private UserRepository userRepo;

    @InjectMocks
    private SupportService supportService;

    private User regularUser;
    private User adminUser;
    private User anotherUser;
    private SupportTicket ticket;

    @BeforeEach
    void setUp() {
        // Regular user
        regularUser = new User();
        regularUser.setId(1L);
        regularUser.setUsername("user");
        regularUser.setFullName("Regular User");
        regularUser.setRole(UserRole.USER);

        // Admin user
        adminUser = new User();
        adminUser.setId(2L);
        adminUser.setUsername("admin");
        adminUser.setFullName("Admin User");
        adminUser.setRole(UserRole.ADMIN);

        // Another regular user
        anotherUser = new User();
        anotherUser.setId(3L);
        anotherUser.setUsername("another");
        anotherUser.setFullName("Another User");
        anotherUser.setRole(UserRole.USER);

        // Sample ticket
        ticket = new SupportTicket();
        ticket.setId(100L);
        ticket.setUser(regularUser);
        ticket.setSubject("Test Ticket");
        ticket.setStatus(SupportTicket.Status.OPEN);
    }

    // ========== openTicket Tests ==========

    @Test
    void openTicket_Success() {
        // Given
        TicketRequestDTO dto = new TicketRequestDTO();
        dto.setUserId(1L);
        dto.setSubject("Help needed");
        dto.setInitial("I have an issue");

        when(userRepo.findById(1L)).thenReturn(Optional.of(regularUser));
        when(ticketRepo.save(any(SupportTicket.class))).thenAnswer(inv -> {
            SupportTicket t = inv.getArgument(0);
            t.setId(100L);
            return t;
        });

        // When
        SupportTicket result = supportService.openTicket(dto);

        // Then
        assertNotNull(result);
        assertEquals("Help needed", result.getSubject());
        assertEquals(SupportTicket.Status.OPEN, result.getStatus());
        verify(ticketRepo, times(1)).save(any(SupportTicket.class));
        verify(msgRepo, times(1)).save(any(SupportMessage.class));
    }

    @Test
    void openTicket_WithoutInitialMessage() {
        // Given
        TicketRequestDTO dto = new TicketRequestDTO();
        dto.setUserId(1L);
        dto.setSubject("Help needed");
        dto.setInitial(null);

        when(userRepo.findById(1L)).thenReturn(Optional.of(regularUser));
        when(ticketRepo.save(any(SupportTicket.class))).thenAnswer(inv -> {
            SupportTicket t = inv.getArgument(0);
            t.setId(100L);
            return t;
        });

        // When
        SupportTicket result = supportService.openTicket(dto);

        // Then
        assertNotNull(result);
        verify(msgRepo, never()).save(any(SupportMessage.class));
    }

    @Test
    void openTicket_UserNotFound() {
        // Given
        TicketRequestDTO dto = new TicketRequestDTO();
        dto.setUserId(999L);
        dto.setSubject("Help needed");

        when(userRepo.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> supportService.openTicket(dto));
        verify(ticketRepo, never()).save(any());
    }

    // ========== getAllTickets Tests ==========

    @Test
    void getAllTickets_AsAdmin_Success() {
        // Given
        when(ticketRepo.findAll()).thenReturn(List.of(ticket));
        when(msgRepo.findTop1ByTicketIdOrderByCreatedAtDesc(100L)).thenReturn(List.of());

        // When
        List<TicketListItemDTO> result = supportService.getAllTickets(adminUser);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(ticketRepo, times(1)).findAll();
    }

    @Test
    void getAllTickets_AsRegularUser_ThrowsAccessDenied() {
        // When & Then
        assertThrows(AccessDeniedException.class, () ->
                supportService.getAllTickets(regularUser)
        );
        verify(ticketRepo, never()).findAll();
    }

    // ========== getUserTickets Tests ==========

    @Test
    void getUserTickets_OwnTickets_Success() {
        // Given
        when(ticketRepo.findByUserId(1L)).thenReturn(List.of(ticket));
        when(msgRepo.findTop1ByTicketIdOrderByCreatedAtDesc(100L)).thenReturn(List.of());

        // When
        List<TicketListItemDTO> result = supportService.getUserTickets(1L, regularUser);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(ticketRepo, times(1)).findByUserId(1L);
    }

    @Test
    void getUserTickets_OtherUserTickets_AsRegularUser_ThrowsAccessDenied() {
        // When & Then
        assertThrows(AccessDeniedException.class, () ->
                supportService.getUserTickets(3L, regularUser)
        );
        verify(ticketRepo, never()).findByUserId(any());
    }

    @Test
    void getUserTickets_OtherUserTickets_AsAdmin_Success() {
        // Given
        when(ticketRepo.findByUserId(1L)).thenReturn(List.of(ticket));
        when(msgRepo.findTop1ByTicketIdOrderByCreatedAtDesc(100L)).thenReturn(List.of());

        // When
        List<TicketListItemDTO> result = supportService.getUserTickets(1L, adminUser);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(ticketRepo, times(1)).findByUserId(1L);
    }

    // ========== getTicketDetails Tests ==========

    @Test
    void getTicketDetails_AsOwner_Success() {
        // Given
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(msgRepo.findByTicketIdOrderByCreatedAtAsc(100L)).thenReturn(List.of());

        // When
        TicketDetailsDTO result = supportService.getTicketDetails(100L, regularUser);

        // Then
        assertNotNull(result);
        assertEquals(100L, result.getId());
        assertEquals("Test Ticket", result.getSubject());
        verify(ticketRepo, times(1)).findById(100L);
    }

    @Test
    void getTicketDetails_AsAdmin_Success() {
        // Given
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(msgRepo.findByTicketIdOrderByCreatedAtAsc(100L)).thenReturn(List.of());

        // When
        TicketDetailsDTO result = supportService.getTicketDetails(100L, adminUser);

        // Then
        assertNotNull(result);
        assertEquals(100L, result.getId());
    }

    @Test
    void getTicketDetails_AsOtherUser_ThrowsAccessDenied() {
        // Given
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));

        // When & Then
        assertThrows(AccessDeniedException.class, () ->
                supportService.getTicketDetails(100L, anotherUser)
        );
    }

    @Test
    void getTicketDetails_TicketNotFound() {
        // Given
        when(ticketRepo.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () ->
                supportService.getTicketDetails(999L, regularUser)
        );
    }

    // ========== postMessage Tests ==========

    @Test
    void postMessage_AsOwner_Success() {
        // Given
        SupportMessageSendDTO dto = new SupportMessageSendDTO();
        dto.setTicketId(100L);
        dto.setBody("My message");
        dto.setClientMsgId("client-123");

        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(msgRepo.save(any(SupportMessage.class))).thenAnswer(inv -> {
            SupportMessage msg = inv.getArgument(0);
            msg.setId(1L);
            return msg;
        });

        // When
        SupportMessageDTO result = supportService.postMessage(dto, regularUser);

        // Then
        assertNotNull(result);
        assertEquals("My message", result.getBody());
        verify(msgRepo, times(1)).save(any(SupportMessage.class));
    }

    @Test
    void postMessage_AsAdmin_Success() {
        // Given
        SupportMessageSendDTO dto = new SupportMessageSendDTO();
        dto.setTicketId(100L);
        dto.setBody("Admin message");
        dto.setClientMsgId("client-456");

        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(msgRepo.save(any(SupportMessage.class))).thenAnswer(inv -> {
            SupportMessage msg = inv.getArgument(0);
            msg.setId(2L);
            return msg;
        });

        // When
        SupportMessageDTO result = supportService.postMessage(dto, adminUser);

        // Then
        assertNotNull(result);
        assertEquals("Admin message", result.getBody());
        verify(msgRepo, times(1)).save(any(SupportMessage.class));
    }

    @Test
    void postMessage_AsOtherUser_ThrowsAccessDenied() {
        // Given
        SupportMessageSendDTO dto = new SupportMessageSendDTO();
        dto.setTicketId(100L);
        dto.setBody("Unauthorized message");
        dto.setClientMsgId("client-789");

        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));

        // When & Then
        assertThrows(AccessDeniedException.class, () ->
                supportService.postMessage(dto, anotherUser)
        );
        verify(msgRepo, never()).save(any());
    }

    @Test
    void postMessage_ToClosedTicket_ThrowsIllegalState() {
        // Given
        ticket.setStatus(SupportTicket.Status.CLOSED);

        SupportMessageSendDTO dto = new SupportMessageSendDTO();
        dto.setTicketId(100L);
        dto.setBody("Message to closed ticket");
        dto.setClientMsgId("client-999");

        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));

        // When & Then
        assertThrows(IllegalStateException.class, () ->
                supportService.postMessage(dto, regularUser)
        );
        verify(msgRepo, never()).save(any());
    }

    @Test
    void postMessage_TicketNotFound() {
        // Given
        SupportMessageSendDTO dto = new SupportMessageSendDTO();
        dto.setTicketId(999L);
        dto.setBody("Message");
        dto.setClientMsgId("client-000");

        when(ticketRepo.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () ->
                supportService.postMessage(dto, regularUser)
        );
    }

    // ========== closeTicket Tests ==========

    @Test
    void closeTicket_AsOwner_Success() {
        // Given
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(ticketRepo.save(any(SupportTicket.class))).thenReturn(ticket);

        // When
        supportService.closeTicket(100L, regularUser);

        // Then
        assertEquals(SupportTicket.Status.CLOSED, ticket.getStatus());
        verify(ticketRepo, times(1)).save(ticket);
    }

    @Test
    void closeTicket_AsAdmin_Success() {
        // Given
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(ticketRepo.save(any(SupportTicket.class))).thenReturn(ticket);

        // When
        supportService.closeTicket(100L, adminUser);

        // Then
        assertEquals(SupportTicket.Status.CLOSED, ticket.getStatus());
        verify(ticketRepo, times(1)).save(ticket);
    }

    @Test
    void closeTicket_AsOtherUser_ThrowsAccessDenied() {
        // Given
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));

        // When & Then
        assertThrows(AccessDeniedException.class, () ->
                supportService.closeTicket(100L, anotherUser)
        );
        verify(ticketRepo, never()).save(any());
    }

    @Test
    void closeTicket_TicketNotFound() {
        // Given
        when(ticketRepo.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () ->
                supportService.closeTicket(999L, regularUser)
        );
    }

    // ========== reopenTicket Tests ==========

    @Test
    void reopenTicket_AsOwner_Success() {
        // Given
        ticket.setStatus(SupportTicket.Status.CLOSED);
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(ticketRepo.save(any(SupportTicket.class))).thenReturn(ticket);

        // When
        supportService.reopenTicket(100L, regularUser);

        // Then
        assertEquals(SupportTicket.Status.OPEN, ticket.getStatus());
        verify(ticketRepo, times(1)).save(ticket);
    }

    @Test
    void reopenTicket_AsAdmin_Success() {
        // Given
        ticket.setStatus(SupportTicket.Status.CLOSED);
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));
        when(ticketRepo.save(any(SupportTicket.class))).thenReturn(ticket);

        // When
        supportService.reopenTicket(100L, adminUser);

        // Then
        assertEquals(SupportTicket.Status.OPEN, ticket.getStatus());
        verify(ticketRepo, times(1)).save(ticket);
    }

    @Test
    void reopenTicket_AsOtherUser_ThrowsAccessDenied() {
        // Given
        when(ticketRepo.findById(100L)).thenReturn(Optional.of(ticket));

        // When & Then
        assertThrows(AccessDeniedException.class, () ->
                supportService.reopenTicket(100L, anotherUser)
        );
        verify(ticketRepo, never()).save(any());
    }

    @Test
    void reopenTicket_TicketNotFound() {
        // Given
        when(ticketRepo.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () ->
                supportService.reopenTicket(999L, regularUser)
        );
    }
}