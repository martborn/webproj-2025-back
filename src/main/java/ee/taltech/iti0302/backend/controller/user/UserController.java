package ee.taltech.iti0302.backend.controller.user;

import ee.taltech.iti0302.backend.dto.user.UserDto;
import ee.taltech.iti0302.backend.exception.ApplicationException;
import ee.taltech.iti0302.backend.service.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @Operation(
            summary = "Get user by id.",
            description = "Getting user by id.",
            tags = {"Users"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "403", description = "Forbidden - unauthorized access")
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> get(@PathVariable Long id) {
        try {
            UserDto dto = service.getById(id);
            return ResponseEntity.ok(dto);
        } catch (ApplicationException e) {
            return ResponseEntity.status(e.getStatusCode()).build();
        }
    }

    @Operation(
            summary = "Get all users.",
            description = "Getting all users from bd.",
            tags = {"Users"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "403", description = "Forbidden - unauthorized access")
    @GetMapping
    public ResponseEntity<List<UserDto>> getAll() {
        List<UserDto> list = service.getAll();
        return ResponseEntity.ok(list);
    }

    // My investments.
    @Operation(
            summary = "Return current user.",
            description = "Returns current user by JWT token.",
            tags = {"Users"}
    )
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "401", description = "OK")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "403", description = "Forbidden - unauthorized access")
    @GetMapping("/me")
    public ResponseEntity<UserDto> me(Authentication auth) {
        if (auth == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        UserDto dto = service.getByUsername(auth.getName());
        return ResponseEntity.ok(dto);
    }
}
