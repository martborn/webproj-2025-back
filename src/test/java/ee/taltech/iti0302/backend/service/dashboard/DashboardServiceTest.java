package ee.taltech.iti0302.backend.service.dashboard;

import ee.taltech.iti0302.backend.dto.dashboard.DashboardStatsDto;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    UserRepository userRepo;

    @InjectMocks
    DashboardService service;

    @Test
    void getCurrentStats_sets_counts_and_usersChange_is_0_first_then_delta() {
        when(userRepo.count()).thenReturn(10L, 12L);

        DashboardStatsDto first = service.getCurrentStats();
        assertEquals(10L, first.getTotalUsers());
        assertEquals(0L, first.getUsersChange()); // previousUsers starts at 0 -> change forced to 0
        assertNotNull(first.getTimestamp());

        DashboardStatsDto second = service.getCurrentStats();
        assertEquals(12L, second.getTotalUsers());
        assertEquals(2L, second.getUsersChange()); // 12 - 10
        assertNotNull(second.getTimestamp());
    }

    @Test
    void getCurrentStats_random_fields_are_in_expected_ranges() {
        when(userRepo.count()).thenReturn(5L);

        DashboardStatsDto stats = service.getCurrentStats();

        assertNotNull(stats.getStockPrice());
        assertTrue(stats.getStockPrice().compareTo(new BigDecimal("100")) >= 0);
        assertTrue(stats.getStockPrice().compareTo(new BigDecimal("200")) <= 0);

        assertNotNull(stats.getStockChangePercent());
        assertTrue(stats.getStockChangePercent().compareTo(new BigDecimal("-3.00")) >= 0);
        assertTrue(stats.getStockChangePercent().compareTo(new BigDecimal("5.00")) <= 0);

        assertNotNull(stats.getTotalValue());
        assertTrue(stats.getTotalValue() >= 1_000_000_000L);
        assertTrue(stats.getTotalValue() <= 2_000_000_000L);

        assertNotNull(stats.getValueChangePercent());
        assertTrue(stats.getValueChangePercent().compareTo(new BigDecimal("-2.00")) >= 0);
        assertTrue(stats.getValueChangePercent().compareTo(new BigDecimal("8.00")) <= 0);

        assertNotNull(stats.getTotalCompanies());
        assertTrue(stats.getTotalCompanies() >= 1000L);
        assertTrue(stats.getTotalCompanies() <= 1500L);

        assertNotNull(stats.getTotalEmployees());
        assertTrue(stats.getTotalEmployees() >= 400L);
        assertTrue(stats.getTotalEmployees() <= 600L);
    }
}
