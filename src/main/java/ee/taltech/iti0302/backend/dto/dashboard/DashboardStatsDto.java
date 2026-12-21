package ee.taltech.iti0302.backend.dto.dashboard;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class DashboardStatsDto {

    private BigDecimal stockPrice;
    private BigDecimal stockChangePercent;

    // Bank valuation
    private Long totalValue;
    private BigDecimal valueChangePercent;

    // Statistics
    private Long totalUsers;
    private Long usersChange;
    private Long totalCompanies;
    private Long companiesChange;
    private Long totalEmployees;
    private Long employeesChange;

    private LocalDateTime timestamp;
}
