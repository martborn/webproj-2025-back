package ee.taltech.iti0302.backend.repository.support;

import ee.taltech.iti0302.backend.entity.support.SupportMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupportMessageRepository extends JpaRepository<SupportMessage, Long> {

    /**
     * Get messages for a ticket in chronological order (oldest first)
     * Used when loading chat history
     */
    List<SupportMessage> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    /**
     * Get last N messages for a ticket (newest first)
     * Used for initial load or pagination
     */
    List<SupportMessage> findTop50ByTicketIdOrderByCreatedAtDesc(Long ticketId);

    /**
     * Get last message for preview
     */
    List<SupportMessage> findTop1ByTicketIdOrderByCreatedAtDesc(Long ticketId);
}