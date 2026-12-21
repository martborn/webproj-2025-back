package ee.taltech.iti0302.backend.service.investment;

import ee.taltech.iti0302.backend.dto.investment.InvestmentRequestDto;
import ee.taltech.iti0302.backend.dto.investment.InvestmentResponseDto;
import ee.taltech.iti0302.backend.entity.investment.Investment;
import ee.taltech.iti0302.backend.entity.startup.Startup;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.mapper.investment.InvestmentMapper;
import ee.taltech.iti0302.backend.repository.investment.InvestmentRepository;
import ee.taltech.iti0302.backend.repository.startup.StartupRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class InvestmentServiceTest {

    @Mock InvestmentRepository investmentRepo;
    @Mock UserRepository userRepo;
    @Mock StartupRepository startupRepo;
    @Mock InvestmentMapper mapper;

    @InjectMocks InvestmentService service;

    private User user;
    private Startup startup;

    @BeforeEach
    void setup() {
        user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setAccount(new BigDecimal("1000.00"));

        startup = new Startup();
        startup.setId(2L);
        startup.setName("S");
        startup.setMinTicket(new BigDecimal("10.00"));
        startup.setMaxTicket(new BigDecimal("500.00"));
        startup.setRaised(new BigDecimal("0.00"));
    }

    @Test
    void delete_missing_throws_404() {
        when(investmentRepo.existsById(99L)).thenReturn(false);

        var ex = assertThrows(ResponseStatusException.class, () -> service.delete(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(investmentRepo, never()).deleteById(anyLong());
    }

    @Test
    void delete_existing_deletes() {
        when(investmentRepo.existsById(10L)).thenReturn(true);

        service.delete(10L);

        verify(investmentRepo).deleteById(10L);
    }

    @Test
    void invest_user_not_found_throws_404() {
        InvestmentRequestDto req = new InvestmentRequestDto();
        req.setUserId(1L);
        req.setStartupId(2L);
        req.setAmount(new BigDecimal("10.00"));

        when(userRepo.findById(1L)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> service.invest(req));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verifyNoInteractions(startupRepo, investmentRepo);
    }

    @Test
    void invest_startup_not_found_throws_404() {
        InvestmentRequestDto req = new InvestmentRequestDto();
        req.setUserId(1L);
        req.setStartupId(2L);
        req.setAmount(new BigDecimal("10.00"));

        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(startupRepo.findById(2L)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> service.invest(req));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verifyNoInteractions(investmentRepo);
    }

    @Test
    void invest_amount_null_throws_400() {
        InvestmentRequestDto req = new InvestmentRequestDto();
        req.setUserId(1L);
        req.setStartupId(2L);
        req.setAmount(null);

        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(startupRepo.findById(2L)).thenReturn(Optional.of(startup));

        var ex = assertThrows(ResponseStatusException.class, () -> service.invest(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verifyNoInteractions(investmentRepo);
    }

    @Test
    void invest_outside_allowed_range_throws_400() {
        InvestmentRequestDto req = new InvestmentRequestDto();
        req.setUserId(1L);
        req.setStartupId(2L);
        req.setAmount(new BigDecimal("9.99"));

        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(startupRepo.findById(2L)).thenReturn(Optional.of(startup));

        var ex = assertThrows(ResponseStatusException.class, () -> service.invest(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verifyNoInteractions(investmentRepo);
    }

    @Test
    void invest_insufficient_funds_throws_422() {
        user.setAccount(new BigDecimal("5.00"));

        InvestmentRequestDto req = new InvestmentRequestDto();
        req.setUserId(1L);
        req.setStartupId(2L);
        req.setAmount(new BigDecimal("10.00"));

        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(startupRepo.findById(2L)).thenReturn(Optional.of(startup));

        var ex = assertThrows(ResponseStatusException.class, () -> service.invest(req));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatusCode());

        verifyNoInteractions(investmentRepo);
    }

    @Test
    void invest_happy_path_updates_balances_saves_and_returns_response() {
        InvestmentRequestDto req = new InvestmentRequestDto();
        req.setUserId(1L);
        req.setStartupId(2L);
        req.setAmount(new BigDecimal("100.00"));

        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(startupRepo.findById(2L)).thenReturn(Optional.of(startup));

        ArgumentCaptor<Investment> invCap = ArgumentCaptor.forClass(Investment.class);
        when(investmentRepo.save(invCap.capture())).thenAnswer(inv -> {
            Investment i = inv.getArgument(0);
            i.setId(55L);
            return i;
        });

        InvestmentResponseDto out = service.invest(req);

        assertEquals(55L, out.getInvestmentId());
        assertEquals(1L, out.getUserId());
        assertEquals(2L, out.getStartupId());
        assertEquals(new BigDecimal("100.00"), out.getAmount());

        assertNotNull(out.getTimestamp());

        assertEquals(new BigDecimal("900.00"), user.getAccount());
        assertEquals(new BigDecimal("100.00"), startup.getRaised());

        assertEquals(new BigDecimal("900.00"), out.getUserNewBalance());
        assertEquals(new BigDecimal("100.00"), out.getStartupNewRaised());

        Investment saved = invCap.getValue();
        assertSame(user, saved.getUser());
        assertSame(startup, saved.getStartup());
        assertEquals(new BigDecimal("100.00"), saved.getAmount());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void list_delegates_to_repo_and_maps_page() {
        Pageable pageable = PageRequest.of(0, 10);

        Investment inv = new Investment(user, startup, new BigDecimal("10.00"), Instant.now());
        Page<Investment> page = new PageImpl<>(List.of(inv), pageable, 1);

        when(investmentRepo.findAll(ArgumentMatchers.<Specification<Investment>>any(), eq(pageable)))
                .thenReturn(page);

        InvestmentResponseDto mapped = new InvestmentResponseDto(
                1L, 1L, 2L,
                new BigDecimal("10.00"),
                Instant.now(),
                new BigDecimal("990.00"),
                new BigDecimal("10.00")
        );
        when(mapper.toResponse(inv)).thenReturn(mapped);

        Page<InvestmentResponseDto> out = service.list(1L, 2L, pageable);

        assertEquals(1, out.getTotalElements());
        assertEquals(1L, out.getContent().get(0).getInvestmentId());

        verify(investmentRepo).findAll(ArgumentMatchers.<Specification<Investment>>any(), eq(pageable));
        verify(mapper).toResponse(inv);
    }
}
