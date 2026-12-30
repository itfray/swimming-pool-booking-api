package pro.itfray.service.organization.registration;

import io.micrometer.observation.annotation.ObservationKeyValue;
import io.micrometer.observation.annotation.Observed;
import io.micrometer.observation.aop.Cardinality;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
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
  @Observed(name = "organization.registration.submit")
  @Transactional(isolation = Isolation.SERIALIZABLE)
  public OrganizationRegistration submit(
      @ObservationKeyValue(value = "name", expression = "name")
          @ObservationKeyValue(value = "email", expression = "contactEmail")
          OrganizationRegistration registration) {
    User applicant = userOwnershipService.getCurrentUser();

    long pendingCount =
        registrationRepository.countByApplicantAndStatus(
            applicant, OrganizationRegistrationStatus.PENDING);

    if (pendingCount >= pendingRegistrationLimit) {
      throw new PendingRegistrationLimitExceededException();
    }

    registration.setApplicant(applicant);
    registration.setSubmittedAt(LocalDateTime.now(clock));
    registration = registrationRepository.saveAndFlush(registration);

    log.debug("An organization registration '{}' was created", registration.getId());

    return registration;
  }

  @Override
  @Transactional(readOnly = true)
  @Observed(name = "organization.registration.get.all")
  public Page<OrganizationRegistration> getAll(
      @ObservationKeyValue(value = "name", expression = "name ?: 'none'")
          @ObservationKeyValue(
              value = "status",
              expression = "status ?: 'none'",
              cardinality = Cardinality.LOW)
          OrganizationRegistrationFilter filter,
      @ObservationKeyValue(value = "page", expression = "pageNumber")
          @ObservationKeyValue(value = "size", expression = "pageSize")
          Pageable pageable) {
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
  @Observed(name = "organization.registration.get")
  @PostAuthorize("@organizationRegistrationOwnershipService.isOwner(returnObject.orElse(null))")
  public Optional<OrganizationRegistration> get(@ObservationKeyValue("id") Long id) {
    return registrationRepository.findById(id);
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  @Transactional(isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "organization.registration.decide")
  public Optional<OrganizationRegistration> decide(
      @ObservationKeyValue("id") Long id,
      @ObservationKeyValue(value = "status", cardinality = Cardinality.LOW)
          OrganizationRegistrationStatus status,
      @Nullable String reason) {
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
      log.warn(
          "An invalid decision '{}' status was attempted for organization registration '{}'",
          status,
          registration.getId());

      throw new InvalidRegistrationDecisionException();
    }

    log.debug(
        "The status of the '{}' organization registration was changed from '{}' to '{}'",
        registration.getId(),
        registration.getStatus(),
        status);

    registration.setStatus(status);
    return Optional.of(registrationRepository.save(registration));
  }
}
