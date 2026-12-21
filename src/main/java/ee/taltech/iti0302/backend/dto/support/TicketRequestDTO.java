package ee.taltech.iti0302.backend.dto.support;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TicketRequestDTO {

    @NotNull
    private Long userId;

    @NotBlank
    private String subject;

    private String initial;

    public String getInitialMessage() { return initial; }

}
