package ee.taltech.iti0302.backend.mapper.user;

import ee.taltech.iti0302.backend.dto.user.UserDto;
import ee.taltech.iti0302.backend.entity.user.User;
import ee.taltech.iti0302.backend.entity.enums.UserRole;
import ee.taltech.iti0302.backend.mapper.Mappable;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper extends Mappable<User, UserDto> {

    @Override
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "account", ignore = true)
    @Mapping(target = "accountNumber", ignore = true)
    User toEntity(UserDto dto);

    @Override
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "account", ignore = true)
    @Mapping(target = "accountNumber", ignore = true)
    void updateEntity(UserDto dto, @MappingTarget User entity);

    @AfterMapping
    default void afterMap(@MappingTarget User entity) {
        if (entity.getRole() == null) {
            entity.setRole(UserRole.USER);
        }
    }
}
