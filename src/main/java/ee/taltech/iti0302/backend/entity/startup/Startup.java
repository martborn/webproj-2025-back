package ee.taltech.iti0302.backend.entity.startup;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
public class Startup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String industry;
    private String stage;
    private String shortDescription;
    private String logoUrl;

    private BigDecimal valuation;
    private BigDecimal raised;
    private BigDecimal minTicket;
    private BigDecimal maxTicket;
}
