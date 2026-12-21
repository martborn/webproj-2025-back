package ee.taltech.iti0302.backend.service.transaction;

import ee.taltech.iti0302.backend.dto.transaction.TransactionCreateDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionSummaryDto;
import ee.taltech.iti0302.backend.entity.enums.TransactionStatus;
import ee.taltech.iti0302.backend.entity.transaction.Transaction;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.mapper.transaction.TransactionMapper;
import ee.taltech.iti0302.backend.repository.transaction.TransactionRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class TransactionServiceTest {

    @Mock UserRepository userRepo;
    @Mock TransactionRepository txRepo;
    @Mock TransactionMapper mapper;

    @InjectMocks TransactionService service;

    private User alice;
    private User bob;

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();

        alice = new User();
        alice.setUsername("alice");
        alice.setAccountNumber("EE111");
        alice.setEmail("a@a.ee");
        alice.setPassword("x");
        alice.setAccount(new BigDecimal("100.00"));

        bob = new User();
        bob.setUsername("bob");
        bob.setAccountNumber("EE222");
        bob.setEmail("b@b.ee");
        bob.setPassword("x");
        bob.setAccount(new BigDecimal("10.00"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void transferFromAuthenticated_user_not_found_throws_401() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.empty());

        var dto = new TransactionCreateDto(null, "EE222", new BigDecimal("1.00"), "x");

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.transferFromAuthenticated("alice", dto));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(txRepo, mapper);
    }

    @Test
    void transferFromAuthenticated_senderAccount_mismatch_throws_403() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        var dto = new TransactionCreateDto("EE999", "EE222", new BigDecimal("1.00"), "x");

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.transferFromAuthenticated("alice", dto));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(txRepo, mapper);
    }

    @Test
    void transferFromAuthenticated_cannot_transfer_to_self_throws_400() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        var dto = new TransactionCreateDto(null, " ee111 ", new BigDecimal("1.00"), "x");

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.transferFromAuthenticated("alice", dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void transferFromAuthenticated_invalid_amount_throws_400() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        // 3 decimals invalid
        var dto = new TransactionCreateDto(null, "EE222", new BigDecimal("1.001"), "x");

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.transferFromAuthenticated("alice", dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void transferFromAuthenticated_account_not_found_for_lock_throws_400() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        var dto = new TransactionCreateDto(null, "EE222", new BigDecimal("1.00"), "x");

        // stable-order lock: EE111 then EE222
        when(userRepo.findByAccountNumberForUpdate("EE111")).thenReturn(Optional.of(alice));
        when(userRepo.findByAccountNumberForUpdate("EE222")).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.transferFromAuthenticated("alice", dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(txRepo, mapper);
    }

    @Test
    void transferFromAuthenticated_insufficient_funds_throws_422() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        var dto = new TransactionCreateDto(null, "EE222", new BigDecimal("1000.00"), "x");

        when(userRepo.findByAccountNumberForUpdate("EE111")).thenReturn(Optional.of(alice));
        when(userRepo.findByAccountNumberForUpdate("EE222")).thenReturn(Optional.of(bob));

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.transferFromAuthenticated("alice", dto));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatusCode());
        verifyNoInteractions(txRepo, mapper);
    }

    @Test
    void transferFromAuthenticated_happy_path_updates_balances_saves_tx_and_maps_dto() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        var dtoIn = new TransactionCreateDto(null, "ee222", new BigDecimal("12.34"), "Lunch");

        when(userRepo.findByAccountNumberForUpdate("EE111")).thenReturn(Optional.of(alice));
        when(userRepo.findByAccountNumberForUpdate("EE222")).thenReturn(Optional.of(bob));

        // txRepo.save returns tx with id (simulate)
        when(txRepo.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId(99L);
            return tx;
        });

        // mapper output
        TransactionDto mapped = new TransactionDto(
                99L,
                "EE111",
                "EE222",
                null,
                null,
                new BigDecimal("12.34"),
                "Lunch",
                TransactionStatus.COMPLETED,
                OffsetDateTime.parse("2026-01-03T00:00:00Z")
        );
        when(mapper.toDto(any(Transaction.class))).thenReturn(mapped);

        var out = service.transferFromAuthenticated("alice", dtoIn);

        assertEquals(99L, out.id());
        assertEquals(new BigDecimal("12.34"), out.amount());
        assertEquals(TransactionStatus.COMPLETED, out.status());

        // balances updated in memory
        assertEquals(new BigDecimal("87.66"), alice.getAccount());
        assertEquals(new BigDecimal("22.34"), bob.getAccount());

        // verify saved tx fields
        ArgumentCaptor<Transaction> txCap = ArgumentCaptor.forClass(Transaction.class);
        verify(txRepo).save(txCap.capture());
        Transaction saved = txCap.getValue();
        assertSame(alice, saved.getSender());
        assertSame(bob, saved.getRecipient());
        assertEquals(new BigDecimal("12.34"), saved.getAmount());
        assertEquals("Lunch", saved.getDescription());
        assertEquals(TransactionStatus.COMPLETED, saved.getStatus());

        verify(mapper).toDto(any(Transaction.class));
    }

    @Test
    void listForAccountChecked_forbidden_when_not_owner_and_not_admin_throws_403() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        // request account belongs to someone else
        var ex = assertThrows(ResponseStatusException.class,
                () -> service.listForAccountChecked("alice", "EE222"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(txRepo);
    }

    @Test
    void listForAccountChecked_allows_admin() {
        // set admin in SecurityContext
        var auth = new UsernamePasswordAuthenticationToken(
                "alice", "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(userRepo.findByAccountNumber("EE222")).thenReturn(Optional.of(bob));
        when(txRepo.findAllWithUsersFor(bob)).thenReturn(List.of());

        var out = service.listForAccountChecked("alice", "EE222");
        assertNotNull(out);
        verify(txRepo).findAllWithUsersFor(bob);
    }

    @Test
    void summaryForMe_to_before_from_throws_400() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));

        var from = OffsetDateTime.parse("2026-01-02T00:00:00Z");
        var to   = OffsetDateTime.parse("2026-01-01T00:00:00Z");

        var ex = assertThrows(ResponseStatusException.class,
                () -> service.summaryForMe("alice", from, to));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(txRepo);
    }

    @Test
    void contactsForMe_limit_defaulting_to_20_when_invalid() {
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(txRepo.findContactsForSender(eq(alice), eq(PageRequest.of(0, 20))))
                .thenReturn(List.of());

        var out = service.contactsForMe("alice", 0);

        assertNotNull(out);
        verify(txRepo).findContactsForSender(eq(alice), eq(PageRequest.of(0, 20)));
    }
}
