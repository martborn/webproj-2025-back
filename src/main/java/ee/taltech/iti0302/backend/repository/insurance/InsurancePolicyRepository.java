package ee.taltech.iti0302.backend.repository.insurance;

import ee.taltech.iti0302.backend.entity.insurance.InsurancePolicy;
import ee.taltech.iti0302.backend.entity.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InsurancePolicyRepository extends JpaRepository<InsurancePolicy, Long> {
    List<InsurancePolicy> findByUserOrderByCreatedAtDesc(User user);
    Optional<InsurancePolicy> findByIdAndUser(Long id, User user);
    boolean existsByPolicyNumber(String policyNumber);
}
