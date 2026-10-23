package pro.itfray.mapper.organization;

import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants.ComponentModel;
import org.mapstruct.Named;
import org.mapstruct.NullValueMappingStrategy;
import pro.itfray.domain.organization.OrganizationFilter;
import pro.itfray.dto.OrganizationFilterDto;

/**
 * Mapper for converting between {@link OrganizationFilterDto} DTOs and {@link OrganizationFilter}
 * entities.
 */
@NullMarked
@Mapper(
    componentModel = ComponentModel.SPRING,
    nullValueMapMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT,
    nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
public interface OrganizationFilterMapper {

  /**
   * Converts an {@link OrganizationFilterDto} DTO to an {@link OrganizationFilter} entity.
   *
   * @param organizationFilterDto the organization filter DTO to convert
   * @return the corresponding organization filter entity
   */
  @Mapping(target = "name", qualifiedByName = "toNormalizedName")
  OrganizationFilter toEntity(@Nullable OrganizationFilterDto organizationFilterDto);

  /**
   * Trims a non-blank organization name and returns {@code null} for blank or null names.
   *
   * @param name the organization name to normalize
   * @return the trimmed name, or {@code null} when the name is blank or null
   */
  @Nullable
  @Named("toNormalizedName")
  default String toNormalizedName(@Nullable String name) {
    return StringUtils.isNotBlank(name) ? name.trim() : null;
  }
}
