package ee.taltech.iti0302.backend.service.dashboard;

import ee.taltech.iti0302.backend.dto.dashboard.DashboardStatsDto;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserRepository userRepository;

    private final Random random = new Random();
    private BigDecimal currentStockPrice = new BigDecimal("127.45");
    private Long currentBankValue = 1200000000L;

    private Long previousUsers = 0L;
    private Long previousCompanies = 0L;
    private Long previousEmployees = 0L;

    public DashboardStatsDto getCurrentStats() {
        DashboardStatsDto stats = new DashboardStatsDto();

        simulateStockPriceChange();
        stats.setStockPrice(currentStockPrice);
        stats.setStockChangePercent(calculateRandomPercent(-3, 5));

        simulateBankValueChange();
        stats.setTotalValue(currentBankValue);
        stats.setValueChangePercent(calculateRandomPercent(-2, 8));

        Long totalUsers = userRepository.count();
        stats.setTotalUsers(totalUsers);
        stats.setUsersChange(calculateChange(totalUsers, previousUsers));
        previousUsers = totalUsers;

        Long totalCompanies = simulateCount(1000, 1500);
        stats.setTotalCompanies(totalCompanies);
        stats.setCompaniesChange(calculateChange(totalCompanies, previousCompanies));
        previousCompanies = totalCompanies;

        Long totalEmployees = simulateCount(400, 600);
        stats.setTotalEmployees(totalEmployees);
        stats.setEmployeesChange(calculateChange(totalEmployees, previousEmployees));
        previousEmployees = totalEmployees;

        stats.setTimestamp(LocalDateTime.now());

        return stats;
    }

    private void simulateStockPriceChange() {
        // Small random change -2 to +3
        BigDecimal change = BigDecimal.valueOf(
                (random.nextDouble() * 5) - 2
        ).setScale(2, RoundingMode.HALF_UP);

        currentStockPrice = currentStockPrice.add(change);

        // Keep price in reasonable range
        if (currentStockPrice.compareTo(new BigDecimal("100")) < 0) {
            currentStockPrice = new BigDecimal("100");
        }
        if (currentStockPrice.compareTo(new BigDecimal("200")) > 0) {
            currentStockPrice = new BigDecimal("200");
        }
    }

    private void simulateBankValueChange() {
        // Small random change -10M to +20M
        long change = ((random.nextLong() * 30_000_000) - 10_000_000);
        currentBankValue += change;

        if (currentBankValue < 1_000_000_000L) {
            currentBankValue = 1_000_000_000L;
        }
        if (currentBankValue > 2_000_000_000L) {
            currentBankValue = 2_000_000_000L;
        }
    }

    private BigDecimal calculateRandomPercent(double min, double max) {
        double value = min + (random.nextDouble() * (max - min));
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private Long calculateChange(Long current, Long previous) {
        if (previous == 0) return 0L;
        return current - previous;
    }

    private Long simulateCount(int min, int max) {
        return (long) (min + random.nextInt(max - min + 1));
    }

}
