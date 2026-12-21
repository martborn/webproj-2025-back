package ee.taltech.iti0302.backend.dto.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.Instant;
import java.util.List;

/**
 * DTO for ticket details including all messages
 * Used when opening a specific ticket/chat
 */
@Data
@AllArgsConstructor
public class TicketDetailsDTO {
    private Long id;
    private Long userId;
    private String userFullName;
    private String subject;
    private String status;  // OPEN, CLOSED
    private Instant createdAt;
    private List<SupportMessageDTO> messages;
}