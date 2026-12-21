package ee.taltech.iti0302.backend.mapper;

import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

public interface Mappable<E, D> {
    D toDto(E entity);
    E toEntity(D dto);
    List<D> toDto(List<E> entities);
    List<E> toEntity(List<D> dtos);
    @Mapping(target= "id", ignore = true)
    void updateEntity(D dto, @MappingTarget E entity);
}
