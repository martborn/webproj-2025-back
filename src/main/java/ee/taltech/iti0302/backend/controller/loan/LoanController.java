package ee.taltech.iti0302.backend.controller.loan;

import ee.taltech.iti0302.backend.dto.loan.LoanApplicationRequestDto;
import ee.taltech.iti0302.backend.dto.loan.LoanDto;
import ee.taltech.iti0302.backend.dto.loan.LoanOfferRequestDto;
import ee.taltech.iti0302.backend.dto.loan.LoanOfferResponseDto;
import ee.taltech.iti0302.backend.service.loan.LoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @Operation(
            summary = "Calculate loan offer",
            description = "Calculates a loan offer based on user financial inputs. Authentication is not required.",
            tags = {"Loans"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @PostMapping("/offer")
    public LoanOfferResponseDto offer(@Valid @RequestBody LoanOfferRequestDto req) {
        return loanService.calculateOffer(req);
    }

    @Operation(
            summary = "Apply for a loan",
            description = "Creates a loan for the authenticated user when successful.",
            tags = {"Loans"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @ApiResponse(responseCode = "401", description = "Unauthorized - not authenticated")
    @ApiResponse(responseCode = "404", description = "User not found")
    @PostMapping("/apply")
    public LoanDto apply(
            @Valid @RequestBody LoanApplicationRequestDto req,
            Authentication authentication
    ) {
        return loanService.apply(authentication, req);
    }

    @Operation(
            summary = "List my loans",
            description = "Returns all loans for the authenticated user.",
            tags = {"Loans"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "401", description = "Unauthorized - not authenticated")
    @GetMapping("/my")
    public List<LoanDto> myLoans(Authentication authentication) {
        return loanService.myLoans(authentication);
    }
}
