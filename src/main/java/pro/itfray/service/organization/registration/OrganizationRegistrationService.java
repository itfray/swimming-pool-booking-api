package pro.itfray.service.organization.registration;

import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;

/** Application use cases for organization registration. */
@NullMarked
public interface OrganizationRegistrationService {

  /**
   * Submits an organization registration for the authenticated local user.
   *
   * @param registration mapped submitted organization profile
   * @return persisted pending application
   */
  OrganizationRegistration submit(OrganizationRegistration registration);

  /** Retrieves a page of applications visible to the authenticated caller. */
  Page<OrganizationRegistration> getAll(
      OrganizationRegistrationFilter filter, Pageable pageable);

  /** Retrieves an application visible to the authenticated caller. */
  Optional<OrganizationRegistration> get(Long id);

  /**
   * Makes a terminal administrator decision on a pending registration.
   *
   * @param id registration identifier
   * @param status approved or rejected status
   * @param reason rejection reason, if rejected
   * @return updated registration or empty when it does not exist
   */
  Optional<OrganizationRegistration> decide(
      Long id,
      OrganizationRegistrationStatus status,
      @Nullable String reason);
}
