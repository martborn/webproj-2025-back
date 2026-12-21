package ee.taltech.iti0302.backend.controller.transaction;

import ee.taltech.iti0302.backend.dto.contact.ContactDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionCreateDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionSummaryDto;
import ee.taltech.iti0302.backend.service.transaction.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @Operation(
            summary = "User makes transaction.",
            description = "Returns created transaction",
            tags = {"Transactions"}
    )
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "401", description = "User not found: ")
    @ApiResponse(responseCode = "403", description = "You can only send from your own account")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @ApiResponse(responseCode = "422", description = "Insufficient funds")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionDto create(Principal principal, @Valid @RequestBody TransactionCreateDto dto) {
        return service.transferFromAuthenticated(principal.getName(), dto);
    }

    @Operation(
            summary = "Get transactions",
            description = "Returns list of all created transactions",
            tags = {"Transactions"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @ApiResponse(responseCode = "403", description = "Forbidden: not your account")
    @GetMapping
    public List<TransactionDto> list(Principal principal, @RequestParam String account) {
        return service.listForAccountChecked(principal.getName(), account);
    }

    @Operation(
            summary = "Get summary of transactions",
            description = "Return summary of income and expenditure in selected time period",
            tags = {"Transactions"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "`to` must be after `from`")
    @ApiResponse(responseCode = "401", description = "User not found")
    @GetMapping("/summary")
    public TransactionSummaryDto summary(Principal principal,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        return service.summaryForMe(principal.getName(), from, to);
    }

    @Operation(
            summary = "Get users that have made transactions between users",
            description = "Return list of users that have send or received money from user",
            tags = {"Transactions"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "401", description = "User not found")
    @GetMapping("/contacts")
    public List<ContactDto> contacts(Principal principal, @RequestParam(defaultValue = "20") int limit) {
        return service.contactsForMe(principal.getName(), limit);
    }
}
