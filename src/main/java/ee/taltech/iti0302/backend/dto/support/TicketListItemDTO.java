package ee.taltech.iti0302.backend.dto.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.Instant;

/**
 * DTO for displaying ticket in a list
 * Used in admin panel and user's ticket list
 */
@Data
@AllArgsConstructor
public class TicketListItemDTO {
    private Long id;
    private Long userId;
    private String userFullName;
    private String subject;
    private String status;  // OPEN, CLOSED
    private Instant createdAt;
    private String lastMessagePreview;  // First 100 chars of last message
    private Long unreadCount;  // Number of unread messages (optional feature)
}