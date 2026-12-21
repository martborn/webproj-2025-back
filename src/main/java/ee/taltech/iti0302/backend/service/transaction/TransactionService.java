package ee.taltech.iti0302.backend.service.transaction;

import ee.taltech.iti0302.backend.dto.contact.ContactDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionCreateDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionSummaryDto;
import ee.taltech.iti0302.backend.entity.transaction.Transaction;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.entity.enums.TransactionStatus;
import ee.taltech.iti0302.backend.mapper.transaction.TransactionMapper;
import ee.taltech.iti0302.backend.repository.transaction.TransactionRepository;
import ee.taltech.iti0302.backend.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;


@Service
public class TransactionService {
    private final UserRepository userRepo;
    private final TransactionRepository txRepo;
    private final TransactionMapper mapper;

    private static final String ACCOUNT_NOT_FOUND_MESSAGE = "Account not found: ";

    public TransactionService(UserRepository userRepo, TransactionRepository txRepo, @Qualifier("transactionMapperImpl") TransactionMapper mapper) {
        this.userRepo = userRepo; this.txRepo = txRepo; this.mapper = mapper;
    }

    @Transactional
    public TransactionDto transferFromAuthenticated(String currentUsername, TransactionCreateDto dto) {
        // 1) Load current user (no lock) to get *their* account number
        User me = userRepo.findByUsername(currentUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found: " + currentUsername));

        String senderAcc = normalize(me.getAccountNumber());

        if (senderAcc == null || senderAcc.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sender account number is missing");
        }

        String recipientAcc = normalize(dto.recipientAccount());

        if (recipientAcc == null || recipientAcc.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recipient account number is missing");
        }

        // if client still sends senderAccount, verify it matches logged-in user
        if (dto.senderAccount() != null && !senderAcc.equals(normalize(dto.senderAccount()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only send from your own account");
        }

        if (senderAcc.equals(recipientAcc)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot transfer to self");
        }
        if (dto.amount().scale() > 2 || dto.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive with max 2 decimals");
        }

        // 2) Lock both accounts in a stable order to avoid deadlocks
        String firstKey  = senderAcc.compareTo(recipientAcc) < 0 ? senderAcc : recipientAcc;
        String secondKey = senderAcc.compareTo(recipientAcc) < 0 ? recipientAcc : senderAcc;

        User first = userRepo.findByAccountNumberForUpdate(firstKey)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, ACCOUNT_NOT_FOUND_MESSAGE + firstKey));
        User second = userRepo.findByAccountNumberForUpdate(secondKey)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, ACCOUNT_NOT_FOUND_MESSAGE + secondKey));

        // Map locked entities back to sender/recipient
        User sender    = first.getAccountNumber().equals(senderAcc) ? first : second;
        User recipient = first.getAccountNumber().equals(recipientAcc) ? first : second;

        if (sender.getAccount().compareTo(dto.amount()) < 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient funds");
        }

        // 3) Apply balances (still in the same DB transaction)
        var amt = dto.amount().setScale(2);
        sender.setAccount(sender.getAccount().subtract(amt));
        recipient.setAccount(recipient.getAccount().add(amt));

        // 4) Persist transaction record
        Transaction tx = new Transaction();
        tx.setSender(sender);
        tx.setRecipient(recipient);
        tx.setAmount(amt);
        tx.setDescription(dto.description());
        tx.setStatus(TransactionStatus.COMPLETED);

        return mapper.toDto(txRepo.save(tx));
    }

    // Keep your normalize helper as-is
    private String normalize(String acc) {
        return acc == null ? null : acc.trim().toUpperCase();
    }

    @Transactional(readOnly = true)
    public List<TransactionDto> listForAccountChecked(String currentUsername, String account) {
        String acc = normalize(account);
        if (acc == null || acc.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account is required");
        }

        User me = userRepo.findByUsername(currentUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "User not found: " + currentUsername));

        String myAcc = normalize(me.getAccountNumber());
        if (!currentUserIsAdmin() && !java.util.Objects.equals(acc, myAcc)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden: not your account");
        }

        User user = userRepo.findByAccountNumber(acc)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, ACCOUNT_NOT_FOUND_MESSAGE + acc));

        return txRepo.findAllWithUsersFor(user).stream().map(mapper::toDto).toList();
    }

    // simple role check using SecurityContext; refine if you use a different authority prefix
    private boolean currentUserIsAdmin() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> {
            String role = a.getAuthority();
            return "ADMIN".equals(role) || "ROLE_ADMIN".equals(role);
        });
    }

    @Transactional(readOnly = true)
    public TransactionSummaryDto summaryForMe(String currentUsername, OffsetDateTime from, OffsetDateTime to) {
        var me = userRepo.findByUsername(currentUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        // safe bounds for Postgres
        OffsetDateTime fromEff = (from != null) ? from : OffsetDateTime.parse("1970-01-01T00:00:00Z");
        OffsetDateTime toEff = (to != null) ? to : OffsetDateTime.parse("9999-12-31T23:59:59Z");

        if (toEff.isBefore(fromEff)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "`to` must be after `from`");
        }

        return txRepo.summarizeFor(me, fromEff, toEff);
    }

    @Transactional(readOnly = true)
    public List<ContactDto> contactsForMe(String currentUsername, int limit) {
        var me = userRepo.findByUsername(currentUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        int safeLimit = (limit <= 0 || limit > 100) ? 20 : limit; // cap at 100
        return txRepo.findContactsForSender(me, PageRequest.of(0, safeLimit));
    }

}
