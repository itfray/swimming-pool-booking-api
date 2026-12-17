package pro.itfray.controller.organization;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;
import pro.itfray.api.OrganizationRegistrationApi;
import pro.itfray.dto.OrganizationRegistrationDto;
import pro.itfray.dto.OrganizationRegistrationRequestDto;
import pro.itfray.mapper.organization.OrganizationRegistrationMapper;
import pro.itfray.service.organization.registration.OrganizationRegistrationService;

/** REST controller for organization registration submissions. */
@Validated
@NullMarked
@RestController
@RequiredArgsConstructor
public class OrganizationRegistrationController implements OrganizationRegistrationApi {

  private final OrganizationRegistrationMapper mapper;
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
}
