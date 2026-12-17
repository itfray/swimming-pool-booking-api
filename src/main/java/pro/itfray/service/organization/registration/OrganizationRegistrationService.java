package pro.itfray.service.organization.registration;

import org.jspecify.annotations.NullMarked;
import pro.itfray.domain.organization.registration.OrganizationRegistration;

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
}
