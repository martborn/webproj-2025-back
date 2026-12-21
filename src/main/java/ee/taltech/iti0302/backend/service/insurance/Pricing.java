package ee.taltech.iti0302.backend.service.insurance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public final class Pricing {
    public record Product(BigDecimal rate, BigDecimal minCoverage, BigDecimal maxCoverage) {}

    // Example rates & bounds
    private static final Map<String, Product> PRODUCTS = Map.of(
            "ACCIDENT", new Product(new BigDecimal("0.005"), new BigDecimal("500"),  new BigDecimal("50000")),
            "TRAVEL",   new Product(new BigDecimal("0.003"), new BigDecimal("200"),  new BigDecimal("20000")),
            "DEVICE",   new Product(new BigDecimal("0.010"), new BigDecimal("100"),  new BigDecimal("5000"))
    );

    public static Product get(String code) { return PRODUCTS.get(code); }

    public static BigDecimal premiumFor(String code, BigDecimal coverage) {
        var p = PRODUCTS.get(code);
        if (p == null) return null;
        if (coverage.compareTo(p.minCoverage()) < 0 || coverage.compareTo(p.maxCoverage()) > 0) return null;
        return coverage.multiply(p.rate()).setScale(2, RoundingMode.HALF_UP);
    }

    private Pricing() {}
}
