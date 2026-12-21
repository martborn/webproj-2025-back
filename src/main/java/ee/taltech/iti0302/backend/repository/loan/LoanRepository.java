package ee.taltech.iti0302.backend.repository.loan;

import ee.taltech.iti0302.backend.entity.loan.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    // Return all loans ordered by creation time (newest first)
    List<Loan> findAllByOrderByCreatedAtDesc();
}
