package ee.taltech.iti0302.backend.service.startup;

import ee.taltech.iti0302.backend.dto.startup.StartupDto;
import ee.taltech.iti0302.backend.entity.startup.Startup;
import ee.taltech.iti0302.backend.mapper.startup.StartupMapper;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class StartupServiceTest {

    @Mock StartupRepository repo;
    @Mock StartupMapper mapper;

    @InjectMocks StartupService service;

    @Test
    void getById_missing_throws_404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> service.getById(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verifyNoInteractions(mapper);
    }

    @Test
    void getById_found_maps_to_dto() {
        Startup s = new Startup();
        s.setId(1L);
        s.setName("Alpha");

        when(repo.findById(1L)).thenReturn(Optional.of(s));

        StartupDto dto = new StartupDto();
        dto.setId(1L);
        dto.setName("Alpha");
        when(mapper.toDto(s)).thenReturn(dto);

        var out = service.getById(1L);

        assertEquals(1L, out.getId());
        assertEquals("Alpha", out.getName());
        verify(mapper).toDto(s);
    }

    @Test
    void create_sets_id_null_defaults_raised_to_zero_and_saves() {
        StartupDto in = new StartupDto();
        in.setId(999L);
        in.setName("Beta");
        in.setValuation(new BigDecimal("100.00"));
        in.setMinTicket(new BigDecimal("10.00"));
        in.setMaxTicket(new BigDecimal("20.00"));
        in.setRaised(null);

        Startup entity = new Startup();
        entity.setId(999L);
        entity.setName("Beta");
        entity.setValuation(new BigDecimal("100.00"));
        entity.setMinTicket(new BigDecimal("10.00"));
        entity.setMaxTicket(new BigDecimal("20.00"));
        entity.setRaised(null);

        when(mapper.toEntity(in)).thenReturn(entity);

        ArgumentCaptor<Startup> savedCap = ArgumentCaptor.forClass(Startup.class);
        when(repo.save(savedCap.capture())).thenAnswer(inv -> {
            Startup arg = inv.getArgument(0);

            assertNull(arg.getId(), "Service must null out id before save");
            assertEquals(0, arg.getRaised().compareTo(new BigDecimal("0.00")),
                    "Service must default raised to 0");

            arg.setId(5L);
            return arg;
        });

        StartupDto outDto = new StartupDto();
        outDto.setId(5L);
        outDto.setName("Beta");
        outDto.setRaised(new BigDecimal("0.00"));
        when(mapper.toDto(any(Startup.class))).thenReturn(outDto);

        var out = service.create(in);

        assertEquals(5L, out.getId());
        assertEquals("Beta", out.getName());
        assertEquals(new BigDecimal("0.00"), out.getRaised());
    }


    @Test
    void create_when_min_gt_max_throws_400_and_does_not_save() {
        StartupDto in = new StartupDto();
        in.setName("Gamma");
        in.setMinTicket(new BigDecimal("100.00"));
        in.setMaxTicket(new BigDecimal("10.00"));

        Startup entity = new Startup();
        entity.setName("Gamma");
        entity.setMinTicket(new BigDecimal("100.00"));
        entity.setMaxTicket(new BigDecimal("10.00"));
        entity.setRaised(new BigDecimal("0.00"));

        when(mapper.toEntity(in)).thenReturn(entity);

        var ex = assertThrows(ResponseStatusException.class, () -> service.create(in));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(repo, never()).save(any());
        verify(mapper, never()).toDto(any(Startup.class));
    }

    @Test
    void getAll_delegates_to_repo_and_maps_page() {
        Pageable pageable = PageRequest.of(0, 10);

        Startup s = new Startup();
        s.setId(1L);
        s.setName("Alpha");

        Page<Startup> page = new PageImpl<>(List.of(s), pageable, 1);

        when(repo.findAll(ArgumentMatchers.<Specification<Startup>>any(), eq(pageable)))
                .thenReturn(page);

        StartupDto dto = new StartupDto();
        dto.setId(1L);
        dto.setName("Alpha");
        when(mapper.toDto(s)).thenReturn(dto);

        Page<StartupDto> out = service.getAll("SEED", "FinTech", "Alp", pageable);

        assertEquals(1, out.getTotalElements());
        assertEquals("Alpha", out.getContent().get(0).getName());

        verify(repo).findAll(ArgumentMatchers.<Specification<Startup>>any(), eq(pageable));
        verify(mapper).toDto(s);
    }
}
