package ee.taltech.iti0302.backend.dto.support;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SupportMessageSendDTO {

    @NotNull
    private Long ticketId;

    @NotNull
    private Long senderUserId;

    @NotBlank
    private String body;

    @NotNull
    private String clientMsgId;
}
