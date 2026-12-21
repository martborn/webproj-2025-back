package ee.taltech.iti0302.backend.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequestDto {
    @NotBlank
    String username;
    @NotBlank
    String password;
}
