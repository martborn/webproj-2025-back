package ee.taltech.iti0302.backend.dto.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.Instant;

/**
 * DTO for a single chat message
 * Used in WebSocket broadcasts and REST API responses
 */
@Data
@AllArgsConstructor
public class SupportMessageDTO {
    private Long id;
    private Long ticketId;
    private Long senderUserId;
    private String senderFullName;
    private String body;
    private Instant createdAt;
}