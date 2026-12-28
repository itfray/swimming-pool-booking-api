package pro.itfray.service.organization.registration;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.UserOrganizationMembership;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.exception.organization.registration.InvalidRegistrationDecisionException;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.exception.organization.registration.TerminalRegistrationDecisionException;
import pro.itfray.repository.organization.OrganizationRegistrationRepository;
import pro.itfray.repository.organization.OrganizationRepository;
import pro.itfray.repository.organization.UserOrganizationMembershipRepository;
import pro.itfray.service.user.UserOwnershipService;

/** Implementation of organization registration submission. */
@Service
@NullMarked
@RequiredArgsConstructor
public class OrganizationRegistrationServiceImpl implements OrganizationRegistrationService {

  private final OrganizationRegistrationRepository registrationRepository;
  private final OrganizationRepository organizationRepository;
  private final UserOrganizationMembershipRepository membershipRepository;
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
    return registrationRepository.save(registration);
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

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  @Transactional(isolation = Isolation.REPEATABLE_READ)
  public Optional<OrganizationRegistration> decide(
      Long id, OrganizationRegistrationStatus status, @Nullable String reason) {
    Optional<OrganizationRegistration> found = registrationRepository.findById(id);
    if (found.isEmpty()) {
      return Optional.empty();
    }

    OrganizationRegistration registration = found.orElseThrow();
    if (registration.getStatus() != OrganizationRegistrationStatus.PENDING) {
      throw new TerminalRegistrationDecisionException();
    }

    if (status == OrganizationRegistrationStatus.APPROVED) {
      Organization organization =
          organizationRepository.saveAndFlush(
              Organization.builder()
                  .name(registration.getName())
                  .contactEmail(registration.getContactEmail())
                  .phoneNumber(registration.getPhoneNumber())
                  .serviceStreetAddress(registration.getServiceStreetAddress())
                  .serviceCity(registration.getServiceCity())
                  .servicePostalCode(registration.getServicePostalCode())
                  .serviceCountry(registration.getServiceCountry())
                  .build());
      membershipRepository.saveAndFlush(
          new UserOrganizationMembership(
              Objects.requireNonNull(registration.getApplicant()), organization));
      registration.setDecisionReason(null);
    } else if (status == OrganizationRegistrationStatus.REJECTED) {
      if (StringUtils.isBlank(reason)) {
        throw new InvalidRegistrationDecisionException();
      }
      registration.setDecisionReason(reason);
    } else {
      throw new InvalidRegistrationDecisionException();
    }

    registration.setStatus(status);
    return Optional.of(registrationRepository.save(registration));
  }
}
