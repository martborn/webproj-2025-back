package ee.taltech.iti0302.backend.repository.investment;

import ee.taltech.iti0302.backend.entity.investment.Investment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface InvestmentRepository extends JpaRepository<Investment, Long>,
        JpaSpecificationExecutor<Investment> {
}
