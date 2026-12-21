package ee.taltech.iti0302.backend.specifications.startup;

import ee.taltech.iti0302.backend.entity.startup.Startup;
import org.springframework.data.jpa.domain.Specification;

public class StartupSpecifications {

    private StartupSpecifications() {}

    public static Specification<Startup> hasStage(String stage) {
        return (root, query, cb) -> (stage == null || stage.isBlank())
                ? cb.conjunction()
                : cb.equal(cb.lower(root.get("stage")), stage.toLowerCase());
    }

    public static Specification<Startup> hasIndustry(String industry) {
        return (root, query, cb) -> (industry == null || industry.isBlank())
                ? cb.conjunction()
                : cb.equal(cb.lower(root.get("industry")), industry.toLowerCase());
    }

    public static Specification<Startup> nameContains(String search) {
        return (root, query, cb) -> (search == null || search.isBlank())
                ? cb.conjunction()
                : cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase() + "%");
    }
}
