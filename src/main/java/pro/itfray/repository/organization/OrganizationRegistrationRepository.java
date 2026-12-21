package pro.itfray.repository.organization;

import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;

/** Repository for organization registration applications. */
@NullMarked
public interface OrganizationRegistrationRepository
    extends JpaRepository<OrganizationRegistration, Long> {

  /** Counts applications with a status for a single applicant. */
  long countByApplicantAndStatus(User applicant, OrganizationRegistrationStatus status);
}
