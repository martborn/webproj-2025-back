package ee.taltech.iti0302.backend.entity.user;

import ee.taltech.iti0302.backend.entity.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Entity
@Table(name = "users")
@ToString(exclude = "password")
@Getter @Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role = UserRole.USER;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(name = "full_name", length = 255)
    private String fullName;

    @Column(name = "account_number", nullable = false, unique = true, length = 34)
    private String accountNumber;

    // We are dealing with money, so we need to use BigDecimal, not Double or Long!
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal account = BigDecimal.ZERO;

    public void setRole(UserRole role) {
        this.role = (role == null) ? UserRole.USER : role;
    }

    @PrePersist
    public void prePersist() {
        if (role == null) role = UserRole.USER;
        if (account == null) account = java.math.BigDecimal.ZERO;
    }
}