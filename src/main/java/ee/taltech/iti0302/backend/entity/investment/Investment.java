package ee.taltech.iti0302.backend.entity.investment;

import ee.taltech.iti0302.backend.entity.startup.Startup;
import ee.taltech.iti0302.backend.entity.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
public class Investment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne @JoinColumn(name="user_id") private User user;
    @ManyToOne @JoinColumn(name="startup_id") private Startup startup;
    @Column(name="created_at") private Instant createdAt;
    private BigDecimal amount;

    public Investment() {}
    public Investment(User user, Startup startup, BigDecimal amount, Instant createdAt) {
        this.user = user;
        this.startup = startup;
        this.amount = amount;
        this.createdAt = createdAt;
    }
}
