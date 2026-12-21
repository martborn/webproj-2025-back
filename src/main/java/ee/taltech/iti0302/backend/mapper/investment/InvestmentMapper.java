package ee.taltech.iti0302.backend.mapper.investment;

import ee.taltech.iti0302.backend.dto.investment.InvestmentResponseDto;
import ee.taltech.iti0302.backend.entity.investment.Investment;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface InvestmentMapper {
    @Mapping(target = "investmentId", source = "id")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "startupId", source = "startup.id")
    @Mapping(target = "amount", source = "amount")
    @Mapping(target = "timestamp", source = "createdAt")
    @Mapping(target = "userNewBalance", ignore = true)
    @Mapping(target = "startupNewRaised", ignore = true)
    InvestmentResponseDto toResponse(Investment investment);

    @AfterMapping
    default void fillComputedFields(Investment investment,
                                    @MappingTarget InvestmentResponseDto dto) {
        if (investment.getUser() != null) {
            dto.setUserNewBalance(investment.getUser().getAccount());
        }
        if (investment.getStartup() != null) {
            dto.setStartupNewRaised(investment.getStartup().getRaised());
        }
    }
}
