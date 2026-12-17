package pro.itfray.repository.organization;

import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import pro.itfray.domain.organization.registration.OrganizationRegistration;

/** Repository for organization registration applications. */
@NullMarked
public interface OrganizationRegistrationRepository
    extends JpaRepository<OrganizationRegistration, Long> {}
