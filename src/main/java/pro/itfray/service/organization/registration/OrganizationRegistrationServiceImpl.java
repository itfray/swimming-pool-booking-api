package pro.itfray.service.organization.registration;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.exception.organization.registration.RegistrationDuringCreationException;
import pro.itfray.repository.organization.OrganizationRegistrationRepository;
import pro.itfray.service.user.UserOwnershipService;

/** Implementation of organization registration submission. */
@Service
@NullMarked
@RequiredArgsConstructor
public class OrganizationRegistrationServiceImpl implements OrganizationRegistrationService {

  private static final String ROLE_ADMIN = "ROLE_ADMIN";

  private final OrganizationRegistrationRepository registrationRepository;
  private final UserOwnershipService userOwnershipService;
  private final OrganizationRegistrationOwnershipService ownershipService;
  private final Clock clock;
  private final int pendingRegistrationLimit;

  @Override
  @Transactional(isolation = Isolation.SERIALIZABLE)
  public OrganizationRegistration submit(OrganizationRegistration registration) {
    User applicant = userOwnershipService.getCurrentUser();

    long pendingCount =
        registrationRepository.countByApplicantAndStatus(
            applicant, OrganizationRegistrationStatus.PENDING);

    if (pendingCount >= pendingRegistrationLimit) {
      throw new PendingRegistrationLimitExceededException();
    }

    registration.setApplicant(applicant);
    registration.setSubmittedAt(LocalDateTime.now(clock));

    try {
      return registrationRepository.save(registration);
    } catch (CannotAcquireLockException e) {
      throw new RegistrationDuringCreationException(e);
    }
  }

  @Override
  @Transactional(readOnly = true)
  public Page<OrganizationRegistration> getAll(
      OrganizationRegistrationFilter filter, Pageable pageable) {
    Specification<OrganizationRegistration> specification =
        ownershipService
            .getApplicantScope()
            .and(OrganizationRegistrationRepository.statusEquals(filter.getStatus()))
            .and(OrganizationRegistrationRepository.nameContainsIgnoreCase(filter.getName()))
            .and(
                OrganizationRegistrationRepository.contactEmailContainsIgnoreCase(
                    filter.getContactEmail()))
            .and(
                OrganizationRegistrationRepository.phoneNumberContainsIgnoreCase(
                    filter.getPhoneNumber()))
            .and(
                OrganizationRegistrationRepository.serviceStreetAddressContainsIgnoreCase(
                    filter.getServiceStreetAddress()))
            .and(
                OrganizationRegistrationRepository.serviceCityContainsIgnoreCase(
                    filter.getServiceCity()))
            .and(
                OrganizationRegistrationRepository.servicePostalCodeContainsIgnoreCase(
                    filter.getServicePostalCode()))
            .and(
                OrganizationRegistrationRepository.serviceCountryContainsIgnoreCase(
                    filter.getServiceCountry()));

    return registrationRepository.findAll(specification, pageable);
  }

  @Override
  @Transactional(readOnly = true)
  @PostAuthorize("@organizationRegistrationOwnershipService.isOwner(returnObject.orElse(null))")
  public Optional<OrganizationRegistration> get(Long id) {
    return registrationRepository.findById(id);
  }
}
