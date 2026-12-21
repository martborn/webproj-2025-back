package ee.taltech.iti0302.backend.service.startup;

import ee.taltech.iti0302.backend.dto.startup.StartupDto;
import ee.taltech.iti0302.backend.entity.startup.Startup;
import ee.taltech.iti0302.backend.mapper.startup.StartupMapper;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
import ee.taltech.iti0302.backend.specifications.startup.StartupSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class StartupService {

    private final StartupRepository repo;
    private final StartupMapper mapper;

    public Page<StartupDto> getAll(String stage, String industry, String search, Pageable pageable) {
        Specification<Startup> spec = Specification.allOf(
                        StartupSpecifications.hasStage(stage),
                        StartupSpecifications.hasIndustry(industry),
                        StartupSpecifications.nameContains(search)
                );

        return repo.findAll(spec, pageable).map(mapper::toDto);
    }

    public StartupDto getById(Long id) {
        Startup s = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Startup not found"));
        return mapper.toDto(s);
    }

    @Transactional
    public StartupDto create(StartupDto dto) {
        Startup entity = mapper.toEntity(dto);
        entity.setId(null);

        if (entity.getRaised() == null) {
            entity.setRaised(BigDecimal.ZERO);
        }

        if (entity.getMinTicket() != null && entity.getMaxTicket() != null
                && entity.getMinTicket().compareTo(entity.getMaxTicket()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minTicket cannot be greater than maxTicket");
        }

        Startup saved = repo.save(entity);
        return mapper.toDto(saved);
    }
}
