package ee.taltech.iti0302.backend.service.insurance;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PricingTest {

    @Test
    void get_known_product_returns_product() {
        var p = Pricing.get("ACCIDENT");
        assertNotNull(p);
        assertEquals(new BigDecimal("0.005"), p.rate());
        assertEquals(new BigDecimal("500"), p.minCoverage());
        assertEquals(new BigDecimal("50000"), p.maxCoverage());
    }

    @Test
    void premiumFor_unknown_pdoruct_returns_null() {
        assertNull(Pricing.premiumFor("NOPE", new BigDecimal("1000")));
    }

    @Test
    void premiumFor_above_max_returns_null() {
        assertNull(Pricing.premiumFor("DEVICE", new BigDecimal("5000.01")));
    }

    @Test
    void premiumFor_below_min_returns_null() {
        assertNull(Pricing.premiumFor("TRAVEL", new BigDecimal("199")));
    }

    @Test
    void premiumFor_valid_computes_scaled_half_up() {
        // 10000 * 0.005 = 50.00
        assertEquals(new BigDecimal("50.00"), Pricing.premiumFor("ACCIDENT", new BigDecimal("10000")));

        // check rounding HALF_UP to 2dp: 333.335 * 0.010 = 3.33335 -> 3.33
        assertEquals(new BigDecimal("3.33"), Pricing.premiumFor("DEVICE", new BigDecimal("333.335")));
    }

}