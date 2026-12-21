package ee.taltech.iti0302.backend.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import ee.taltech.iti0302.backend.entity.enums.UserRole;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UserDto {
    private Long id;

    @NotBlank
    @Size(max = 100)
    private String username;

    private UserRole role; // ADMIN/USER

    @NotBlank @Email @Size(max = 255)
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank @Size(min = 8, max = 255)
    private String password;

    @Size(max = 255)
    private String fullName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal account;

    @Size(max = 34)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String accountNumber;

}