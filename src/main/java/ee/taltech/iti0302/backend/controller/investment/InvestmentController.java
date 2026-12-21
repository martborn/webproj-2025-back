package ee.taltech.iti0302.backend.controller.investment;

import ee.taltech.iti0302.backend.dto.investment.InvestmentRequestDto;
import ee.taltech.iti0302.backend.dto.investment.InvestmentResponseDto;
import ee.taltech.iti0302.backend.service.investment.InvestmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/investments")
@RequiredArgsConstructor
public class InvestmentController {

    private final InvestmentService service;

    @Operation(
            summary = "Create investment",
            description = "Creates a new investment for a user into a startup.",
            tags = {"Investment"}
    )
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Bad request (e.g., outside allowed range)")
    @ApiResponse(responseCode = "404", description = "User not found / Startup not found")
    @ApiResponse(responseCode = "422", description = "Insufficient funds")
    @PostMapping
    public ResponseEntity<InvestmentResponseDto> invest(@Valid @RequestBody InvestmentRequestDto dto) {
        InvestmentResponseDto body = service.invest(dto);
        URI location = URI.create("/api/investments/" + body.getInvestmentId());
        return ResponseEntity.created(location).body(body);
    }

    @Operation(
            summary = "List investments",
            description = "Returns a paginated list of investments, optionally filtered by userId and/or startupId.",
            tags = {"Investment"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "Invalid request parameters")
    @GetMapping
    public Page<InvestmentResponseDto> list(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long startupId,
            Pageable pageable
    ) {
        return service.list(userId, startupId, pageable);
    }

    @Operation(
            summary = "Delete investment",
            description = "Deletes an investment by its ID.",
            tags = {"Investment"}
    )
    @ApiResponse(responseCode = "204", description = "No Content (deleted)")
    @ApiResponse(responseCode = "404", description = "Investment not found")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
