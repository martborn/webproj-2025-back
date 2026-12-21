package ee.taltech.iti0302.backend.mapper.loan;

import ee.taltech.iti0302.backend.dto.loan.LoanDto;
import ee.taltech.iti0302.backend.entity.loan.Loan;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface LoanMapper {
    LoanDto toDto(Loan entity);
    List<LoanDto> toDto(List<Loan> entities);
}
