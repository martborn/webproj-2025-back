package ee.taltech.iti0302.backend.controller.startup;

import ee.taltech.iti0302.backend.dto.startup.StartupDto;
import ee.taltech.iti0302.backend.service.startup.StartupService;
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
@RequestMapping("/api/startups")
@RequiredArgsConstructor
public class StartupController {

    private final StartupService service;

    @Operation(
            summary = "List startups",
            description = "Returns a paginated list of startups. Optional filters: stage, industry, search.",
            tags = {"Startups"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @GetMapping
    public Page<StartupDto> getAll(
            @RequestParam(required = false) String stage,
            @RequestParam(required = false) String industry,
            @RequestParam(required = false) String search,
            Pageable pageable
    ) {
        return service.getAll(stage, industry, search, pageable);
    }

    @Operation(
            summary = "Get startup by id",
            description = "Returns one startup by id.",
            tags = {"Startups"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "404", description = "Startup not found")
    @GetMapping("/{id}")
    public StartupDto getOne(@PathVariable Long id) {
        return service.getById(id);
    }

    @Operation(
            summary = "Create startup",
            description = "Creates a new startup.",
            tags = {"Startups"}
    )
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @PostMapping
    public ResponseEntity<StartupDto> create(@Valid @RequestBody StartupDto dto) {
        StartupDto created = service.create(dto);
        return ResponseEntity
                .created(URI.create("/api/startups/" + created.getId()))
                .body(created);
    }
}
