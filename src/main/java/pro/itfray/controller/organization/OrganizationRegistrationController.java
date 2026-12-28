package pro.itfray.controller.organization;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;
import pro.itfray.api.OrganizationRegistrationApi;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.dto.OrganizationRegistrationDecisionDto;
import pro.itfray.dto.OrganizationRegistrationDto;
import pro.itfray.dto.OrganizationRegistrationFilterDto;
import pro.itfray.dto.OrganizationRegistrationPageDto;
import pro.itfray.dto.OrganizationRegistrationRequestDto;
import pro.itfray.mapper.organization.OrganizationRegistrationFilterMapper;
import pro.itfray.mapper.organization.OrganizationRegistrationMapper;
import pro.itfray.mapper.organization.OrganizationRegistrationPageMapper;
import pro.itfray.service.organization.registration.OrganizationRegistrationService;

/** REST controller for organization registration submissions. */
@Validated
@NullMarked
@RestController
@RequiredArgsConstructor
public class OrganizationRegistrationController implements OrganizationRegistrationApi {

  private final OrganizationRegistrationMapper mapper;
  private final OrganizationRegistrationFilterMapper filterMapper;
  private final OrganizationRegistrationPageMapper pageMapper;
  private final OrganizationRegistrationService service;

  /**
   * Submits an organization registration for the authenticated local user.
   *
   * @param request organization profile to submit
   * @return created pending application
   */
  @Override
  public ResponseEntity<OrganizationRegistrationDto> submitOrganizationRegistration(
      OrganizationRegistrationRequestDto request) {
    OrganizationRegistrationDto registration =
        mapper.toDto(service.submit(mapper.toEntity(request)));
    return ResponseEntity.status(HttpStatus.CREATED).body(registration);
  }

  @Override
  public ResponseEntity<OrganizationRegistrationPageDto> getOrganizationRegistrations(
      @Nullable OrganizationRegistrationFilterDto filterDto, Pageable pageable) {
    OrganizationRegistrationFilter filter = filterMapper.toEntity(filterDto);
    Page<OrganizationRegistrationDto> registrations =
        service.getAll(filter, pageable).map(mapper::toDto);
    return ResponseEntity.ok(pageMapper.toDto(registrations));
  }

  @Override
  public ResponseEntity<OrganizationRegistrationDto> getOrganizationRegistration(Long id) {
    return service
        .get(id)
        .map(mapper::toDto)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @Override
  public ResponseEntity<OrganizationRegistrationDto> decideOrganizationRegistration(
      Long id, OrganizationRegistrationDecisionDto decision) {
    OrganizationRegistrationStatus status =
        OrganizationRegistrationStatus.valueOf(decision.getStatus().getValue());
    return service
        .decide(id, status, decision.getReason())
        .map(mapper::toDto)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }
}
