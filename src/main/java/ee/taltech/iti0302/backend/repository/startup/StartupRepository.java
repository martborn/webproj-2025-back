package ee.taltech.iti0302.backend.repository.startup;

import ee.taltech.iti0302.backend.entity.startup.Startup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface StartupRepository extends JpaRepository<Startup, Long>,
        JpaSpecificationExecutor<Startup> {
}
