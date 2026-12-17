package pro.itfray.mapper.organization;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants.ComponentModel;
import org.mapstruct.NullValueMappingStrategy;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.dto.OrganizationRegistrationDto;
import pro.itfray.dto.OrganizationRegistrationRequestDto;

/** Maps organization registration applications to API DTOs. */
@NullMarked
@Mapper(
    componentModel = ComponentModel.SPRING,
    nullValueMapMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT,
    nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
public interface OrganizationRegistrationMapper {

  /**
   * Converts a registration request DTO to a new application entity.
   *
   * @param request submitted organization profile
   * @return application entity
   */
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "applicant", ignore = true)
  @Mapping(target = "status", ignore = true)
  @Mapping(target = "submittedAt", ignore = true)
  @Mapping(target = "decisionReason", ignore = true)
  OrganizationRegistration toEntity(@Nullable OrganizationRegistrationRequestDto request);

  /**
   * Converts an application entity to its response DTO.
   *
   * @param registration application entity
   * @return application response
   */
  @Mapping(target = "applicantUid", source = "applicant.uid")
  OrganizationRegistrationDto toDto(@Nullable OrganizationRegistration registration);

  /** Converts the application status to its API representation. */
  default OrganizationRegistrationDto.StatusEnum map(OrganizationRegistrationStatus status) {
    return OrganizationRegistrationDto.StatusEnum.valueOf(status.name());
  }

  /** Converts the UTC entity timestamp to the API's absolute timestamp representation. */
  default Instant map(LocalDateTime timestamp) {
    return timestamp.toInstant(ZoneOffset.UTC);
  }
}
