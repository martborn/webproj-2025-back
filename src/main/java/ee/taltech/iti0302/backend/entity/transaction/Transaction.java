package ee.taltech.iti0302.backend.entity.transaction;

import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.entity.enums.TransactionStatus;
import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "transactions",
        indexes = {
        @Index(name="idx_tx_sender", columnList = "sender_id"),
        @Index(name="idx_tx_recipient", columnList = "recipient_id"),
        @Index(name="idx_tx_created_at", columnList = "created_at")
        })

@Getter @Setter
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status = TransactionStatus.COMPLETED;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
