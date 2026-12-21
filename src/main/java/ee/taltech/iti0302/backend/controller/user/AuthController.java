package ee.taltech.iti0302.backend.controller.user;

import ee.taltech.iti0302.backend.dto.user.LoginRequestDto;
import ee.taltech.iti0302.backend.dto.user.LoginResponseDto;
import ee.taltech.iti0302.backend.dto.user.UserDto;
import ee.taltech.iti0302.backend.service.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class AuthController {

    private final UserService service;

    @Operation(
            summary = "User login to the system.",
            description = "Returning JWT token in case of successes logging.",
            tags = {"Authentication"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "400", description = "Wrong password")
    @PostMapping("/login")
    public LoginResponseDto login(@RequestBody LoginRequestDto request) {
        try {
            return service.login(request);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @Operation(
            summary = "Create user.",
            description = "Creating user in system.",
            tags = {"Authentication"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "409", description = "Username or email already exists in system")
    @ApiResponse(responseCode = "400", description = "Bad request")
    @PostMapping("/users")
    public ResponseEntity<UserDto> create(@Valid @RequestBody UserDto dto) {
        UserDto created = service.create(dto);
        return ResponseEntity
                .created(URI.create("/users" + created.getId()))
                .body(created);
    }
}
