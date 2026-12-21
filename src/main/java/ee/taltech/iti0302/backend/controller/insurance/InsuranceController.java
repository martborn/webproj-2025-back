package ee.taltech.iti0302.backend.controller.insurance;

import ee.taltech.iti0302.backend.dto.insurance.InsurancePolicyCreateDto;
import ee.taltech.iti0302.backend.dto.insurance.InsurancePolicyDto;
import ee.taltech.iti0302.backend.service.insurance.InsuranceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/insurance/policies")
public class InsuranceController {

    private final InsuranceService service;

    public InsuranceController(InsuranceService service) {
        this.service = service;
    }

    @Operation(
            summary = "Create insurance for user",
            description = "Creates insurance form for user",
            tags = {"Insurance"}
    )
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @ApiResponse(responseCode = "401", description = "User not found")
    @ApiResponse(responseCode = "422", description = "Insufficient funds for premium")
    @ApiResponse(responseCode = "503", description = "Could not allocate policy number")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InsurancePolicyDto create(Principal principal, @Valid @RequestBody InsurancePolicyCreateDto dto) {
        return service.createForMe(principal.getName(), dto);
    }

    @Operation(
            summary = "Get all insurances for user",
            description = "Return list of insurances owned by user",
            tags = {"Insurance"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "401", description = "User not found")
    @GetMapping
    public List<InsurancePolicyDto> list(Principal principal) {
        return service.listMine(principal.getName());
    }

    @Operation(
            summary = "Get user insurance by id",
            description = "Return insurance searched by id",
            tags = {"Insurance"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "401", description = "User not found")
    @ApiResponse(responseCode = "404", description = "Policy not found")
    @GetMapping("/{id}")
    public InsurancePolicyDto getOne(Principal principal, @PathVariable Long id) {
        return service.getMine(principal.getName(), id);
    }

    @Operation(
            summary = "Cancel user insurance",
            description = "Cancel selected insurance of user",
            tags = {"Insurance"}
    )
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "401", description = "User not found")
    @ApiResponse(responseCode = "404", description = "Policy not found")
    @ApiResponse(responseCode = "422", description = "Policy cannot be canceled")
    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.CREATED)
    public InsurancePolicyDto cancel(Principal principal, @PathVariable Long id) {
        return service.cancelMine(principal.getName(), id);
    }


}
