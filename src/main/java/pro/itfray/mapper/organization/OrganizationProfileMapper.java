package pro.itfray.mapper.organization;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants.ComponentModel;
import org.mapstruct.Named;
import org.mapstruct.NullValueMappingStrategy;
import pro.itfray.domain.organization.Organization;
import pro.itfray.dto.OrganizationProfileDto;

/**
 * Mapper for converting between {@link Organization} entities and {@link OrganizationProfileDto}
 * DTOs.
 */
@NullMarked
@Mapper(
    componentModel = ComponentModel.SPRING,
    nullValueMapMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT,
    nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
public interface OrganizationProfileMapper {

  /**
   * Converts an {@link Organization} entity to an {@link OrganizationProfileDto} DTO.
   *
   * @param organization the organization entity to convert
   * @return the corresponding organization profile DTO
   */
  @Named("toDto")
  OrganizationProfileDto toDto(@Nullable Organization organization);
}
