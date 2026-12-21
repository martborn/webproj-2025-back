package ee.taltech.iti0302.backend.repository.support;

import ee.taltech.iti0302.backend.entity.support.SupportTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    /**
     * Find all tickets for a specific user
     * Used to show user's ticket list
     */
    List<SupportTicket> findByUserId(Long userId);

    /**
     * Find tickets by status
     * Useful for filtering open/closed tickets
     */
    List<SupportTicket> findByStatus(SupportTicket.Status status);

    /**
     * Find tickets by user and status
     */
    List<SupportTicket> findByUserIdAndStatus(Long userId, SupportTicket.Status status);
}