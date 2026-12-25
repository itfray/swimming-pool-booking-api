package pro.itfray.service.organization.registration;

import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;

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
}
