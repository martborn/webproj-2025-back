package ee.taltech.iti0302.backend.dto.startup;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class StartupCreateDto {

    @NotBlank
    private String name;

    private String industry;
    private String stage;

    @Size(max = 1024)
    private String shortDescription;

    private String logoUrl;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal valuation;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal minTicket;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal maxTicket;
}
