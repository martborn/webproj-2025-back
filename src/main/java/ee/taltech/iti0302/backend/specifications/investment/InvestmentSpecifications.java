package ee.taltech.iti0302.backend.specifications.investment;

import ee.taltech.iti0302.backend.entity.investment.Investment;
import org.springframework.data.jpa.domain.Specification;

public class InvestmentSpecifications {


    private InvestmentSpecifications() {
    }

    public static Specification<Investment> hasUserId(Long userId) {
        return (root, query, cb) -> userId == null
                ? cb.conjunction()
                : cb.equal(root.get("user").get("id"), userId);
    }

    public static Specification<Investment> hasStartupId(Long startupId) {
        return (root, query, cb) -> startupId == null
                ? cb.conjunction()
                : cb.equal(root.get("startup").get("id"), startupId);
    }
}
