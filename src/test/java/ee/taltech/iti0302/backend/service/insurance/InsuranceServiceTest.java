package ee.taltech.iti0302.backend.service.insurance;

import ee.taltech.iti0302.backend.dto.insurance.InsurancePolicyCreateDto;
import ee.taltech.iti0302.backend.entity.insurance.InsurancePolicy;
import ee.taltech.iti0302.backend.entity.insurance.PolicyStatus;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.repository.insurance.InsurancePolicyRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class InsuranceServiceTest {

    @Mock InsurancePolicyRepository repo;
    @Mock UserRepository userRepo;

    @InjectMocks InsuranceService service;

    private User me;

    @BeforeEach
    void setup() {
        me = new User();
        me.setUsername("alice");
        me.setAccountNumber("EE111");
        me.setEmail("a@a.ee");
        me.setPassword("x");
        me.setAccount(new BigDecimal("1000.00"));
    }

    @Test
    void createForMe_user_not_found_throws_401() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.empty());

        var dto = new InsurancePolicyCreateDto("ACCIDENT", new BigDecimal("1000.00"),
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                null);

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.createForMe("alice", dto));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(repo);
    }

    @Test
    void createForMe_end_before_start_throws_400() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));

        var dto = new InsurancePolicyCreateDto("ACCIDENT", new BigDecimal("1000.00"),
                OffsetDateTime.parse("2026-01-02T00:00:00Z"),
                OffsetDateTime.parse("2026-01-01T00:00:00Z"));

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.createForMe("alice", dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(repo);
        verify(userRepo, never()).save(any());
    }

    @Test
    void createForMe_unknown_product_throws_400() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));

        var dto = new InsurancePolicyCreateDto("NOPE", new BigDecimal("1000.00"),
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                null);

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.createForMe("alice", dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(repo);
    }

    @Test
    void createForMe_insufficient_funds_throws_422_and_does_not_save_policy() {
        me.setAccount(new BigDecimal("10.00"));
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));

        var dto = new InsurancePolicyCreateDto("ACCIDENT", new BigDecimal("10000.00"),
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                null); // premium = 50.00 > 10.00

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.createForMe("alice", dto));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatusCode());
        verify(repo, never()).save(any());
        verify(userRepo, never()).save(any()); // user save happens only after fund check
    }

    @Test
    void createForMe_policy_number_allocation_failure_throws_503() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));
        // force collisions 5 times
        when(repo.existsByPolicyNumber(anyString())).thenReturn(true);

        var dto = new InsurancePolicyCreateDto("TRAVEL", new BigDecimal("1000.00"),
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                null);

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.createForMe("alice", dto));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        verify(repo, never()).save(any());
        verify(userRepo, never()).save(any());
    }

    @Test
    void createForMe_happy_path_debits_user_defaults_endDate_saves_policy_and_returns_dto() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));
        when(repo.existsByPolicyNumber(anyString())).thenReturn(false);

        // capture saved policy
        ArgumentCaptor<InsurancePolicy> policyCaptor = ArgumentCaptor.forClass(InsurancePolicy.class);
        when(repo.save(policyCaptor.capture())).thenAnswer(inv -> {
            InsurancePolicy p = inv.getArgument(0);
            // simulate DB assigning id + createdAt
            try {
                var idField = InsurancePolicy.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(p, 123L);
            } catch (Exception e) {
                throw new AssertionError("Failed to set InsurancePolicy.id via reflection", e);
            }
            p.setCreatedAt(OffsetDateTime.parse("2026-01-03T00:00:00Z"));
            return p;
        });

        when(userRepo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var start = OffsetDateTime.parse("2026-01-01T00:00:00Z");
        var dto = new InsurancePolicyCreateDto(" accident ", new BigDecimal("10000.00"), start, null);

        var out = service.createForMe("alice", dto);

        // premium: 10000 * 0.005 = 50.00
        assertEquals(new BigDecimal("50.00"), out.premium());
        assertEquals(new BigDecimal("10000.00"), out.coverageAmount());
        assertEquals("ACCIDENT", out.provider());
        assertNotNull(out.policyNumber());
        assertEquals(PolicyStatus.ACTIVE, out.status());

        // user debited
        assertEquals(new BigDecimal("950.00"), me.getAccount());
        verify(userRepo).save(me);

        // policy saved with default endDate = +1 year
        var saved = policyCaptor.getValue();
        assertEquals(me, saved.getUser());
        assertEquals("ACCIDENT", saved.getProvider());
        assertEquals(new BigDecimal("50.00"), saved.getPremium());
        assertEquals(new BigDecimal("10000.00"), saved.getCoverageAmount());
        assertEquals(start, saved.getStartDate());
        assertEquals(start.plusYears(1), saved.getEndDate());
        assertEquals(PolicyStatus.ACTIVE, saved.getStatus());
    }

    @Test
    void listMine_user_not_found_throws_401() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class, () -> service.listMine("alice"));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void getMine_policy_not_found_throws_404() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));
        when(repo.findByIdAndUser(99L, me)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> service.getMine("alice", 99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void cancelMine_non_cancelable_status_throws_422() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));

        InsurancePolicy p = new InsurancePolicy();
        p.setUser(me);
        p.setProvider("ACCIDENT");
        p.setPolicyNumber("X");
        p.setPremium(new BigDecimal("1.00"));
        p.setCoverageAmount(new BigDecimal("100.00"));
        p.setStartDate(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        p.setEndDate(OffsetDateTime.parse("2027-01-01T00:00:00Z"));
        p.setStatus(PolicyStatus.EXPIRED);

        when(repo.findByIdAndUser(1L, me)).thenReturn(Optional.of(p));

        var ex = assertThrows(ResponseStatusException.class, () -> service.cancelMine("alice", 1L));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatusCode());
        assertEquals(PolicyStatus.EXPIRED, p.getStatus()); // unchanged
    }

    @Test
    void cancelMine_active_sets_cancelled() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(me));

        InsurancePolicy p = new InsurancePolicy();
        p.setUser(me);
        p.setProvider("ACCIDENT");
        p.setPolicyNumber("X");
        p.setPremium(new BigDecimal("1.00"));
        p.setCoverageAmount(new BigDecimal("100.00"));
        p.setStartDate(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        p.setEndDate(OffsetDateTime.parse("2027-01-01T00:00:00Z"));
        p.setStatus(PolicyStatus.ACTIVE);

        when(repo.findByIdAndUser(1L, me)).thenReturn(Optional.of(p));

        var dto = service.cancelMine("alice", 1L);

        assertEquals(PolicyStatus.CANCELLED, dto.status());
        assertEquals(PolicyStatus.CANCELLED, p.getStatus()); // in-memory updated
    }
}
