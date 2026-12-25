package pro.itfray.service.organization.registration;

import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.repository.organization.OrganizationRegistrationRepository;
import pro.itfray.service.ownership.AbstractOwnershipService;

/**
 * Resolves the current caller's ownership and visibility scope for organization registrations.
 *
 * <p>Administrators can access all registrations, while applicants are restricted to registrations
 * associated with their user account.
 */
@Service
@NullMarked
@RequiredArgsConstructor
public class OrganizationRegistrationOwnershipService extends AbstractOwnershipService {

  /**
   * Creates a visibility scope containing the organization registrations available to the current
   * applicant.
   *
   * @return an unrestricted scope for administrators; otherwise, registrations owned by the
   *     authenticated applicant
   */
  public Specification<OrganizationRegistration> getApplicantScope() {
    Authentication authentication = currentAuthentication();
    if (isAdmin(authentication)) {
      return (registration, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    }
    return OrganizationRegistrationRepository.applicantUidEquals(getUserUid(authentication));
  }

  /**
   * Checks whether the current user owns the supplied organization registration.
   *
   * @param organizationRegistration the registration to check, or {@code null}
   * @return {@code true} when the registration is absent or the current user is an administrator or
   *     its applicant
   */
  public boolean isOwner(@Nullable OrganizationRegistration organizationRegistration) {
    if (organizationRegistration == null) {
      return true;
    }

    Authentication authentication = currentAuthentication();
    return isAdmin(authentication)
        || Objects.requireNonNull(organizationRegistration.getApplicant())
            .getUid()
            .equals(getUserUid(authentication));
  }
}
