package ee.taltech.iti0302.backend.mapper.transaction;

import ee.taltech.iti0302.backend.dto.transaction.TransactionDto;
import ee.taltech.iti0302.backend.entity.transaction.Transaction;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface TransactionMapper {
    @Mapping(target="senderAccount", source="sender.accountNumber")
    @Mapping(target="recipientAccount", source="recipient.accountNumber")
    @Mapping(target="senderName", source="sender.fullName")
    @Mapping(target="recipientName", source="recipient.fullName")
    TransactionDto toDto(Transaction tx);
}
