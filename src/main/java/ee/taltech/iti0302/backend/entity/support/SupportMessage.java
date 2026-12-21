package ee.taltech.iti0302.backend.entity.support;

import ee.taltech.iti0302.backend.entity.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "support_messages",
        indexes = {
                @Index(name = "idx_support_messages_ticket", columnList = "ticket_id")
        }
)
@Getter @Setter
public class SupportMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_user_id", nullable = false)
    private User sender;

    @Column(nullable = false, length = 4000)
    private String body;

    @Column(name = "client_msg_id", nullable = false, length = 36)
    private String clientMsgId;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
