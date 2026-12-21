package ee.taltech.iti0302.backend.dto.startup;

import lombok.Data;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Data
public class StartupDto {
    private Long id;

    @NotBlank
    @Size(max = 255)
    private String name;

    @Size(max = 100)
    private String industry;

    @Size(max = 50)
    private String stage;

    @DecimalMin(value = "0.00")
    private BigDecimal valuation;

    @DecimalMin(value = "0.00")
    private BigDecimal raised;

    @DecimalMin(value = "0.00")
    private BigDecimal minTicket;

    @DecimalMin(value = "0.00")
    private BigDecimal maxTicket;

    @Size(max = 512)
    private String logoUrl;

    @Size(max = 1024)
    private String shortDescription;
}
