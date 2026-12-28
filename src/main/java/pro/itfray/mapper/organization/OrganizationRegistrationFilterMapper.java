package pro.itfray.mapper.organization;

import static pro.itfray.dto.OrganizationRegistrationFilterDto.StatusEnum;

import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants.ComponentModel;
import org.mapstruct.Named;
import org.mapstruct.NullValueMappingStrategy;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.dto.OrganizationRegistrationFilterDto;

/** Maps organization registration filter DTOs to domain filters. */
@NullMarked
@Mapper(
    componentModel = ComponentModel.SPRING,
    nullValueMapMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT,
    nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
public interface OrganizationRegistrationFilterMapper {

  /** Converts an API filter DTO to a domain filter. */
  @Mapping(target = "status", qualifiedByName = "toStatus")
  @Mapping(target = "name", qualifiedByName = "toNormalizedValue")
  @Mapping(target = "contactEmail", qualifiedByName = "toNormalizedValue")
  @Mapping(target = "phoneNumber", qualifiedByName = "toNormalizedValue")
  @Mapping(target = "serviceStreetAddress", qualifiedByName = "toNormalizedValue")
  @Mapping(target = "serviceCity", qualifiedByName = "toNormalizedValue")
  @Mapping(target = "servicePostalCode", qualifiedByName = "toNormalizedValue")
  @Mapping(target = "serviceCountry", qualifiedByName = "toNormalizedValue")
  OrganizationRegistrationFilter toEntity(@Nullable OrganizationRegistrationFilterDto filter);

  /** Converts an API status enum to a domain status. */
  @Nullable
  @Named("toStatus")
  default OrganizationRegistrationStatus toStatus(@Nullable StatusEnum status) {
    if (status == null) {
      return null;
    }

    return OrganizationRegistrationStatus.valueOf(status.name());
  }

  /** Trims a non-blank filter value and returns null for blank values. */
  @Nullable
  @Named("toNormalizedValue")
  default String toNormalizedValue(@Nullable String value) {
    return StringUtils.isNotBlank(value) ? value.trim() : null;
  }
}
