package ee.taltech.iti0302.backend.mapper.startup;

import ee.taltech.iti0302.backend.dto.startup.StartupCreateDto;
import ee.taltech.iti0302.backend.dto.startup.StartupDto;
import ee.taltech.iti0302.backend.entity.startup.Startup;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring")
public interface StartupMapper {
    StartupDto toDto(Startup entity);
    List<StartupDto> toDto(List<Startup> entities);
    Startup toEntity(StartupDto dto);
    Startup toEntity(StartupCreateDto dto);
}

