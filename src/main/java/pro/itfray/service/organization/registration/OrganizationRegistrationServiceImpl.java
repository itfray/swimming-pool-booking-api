package pro.itfray.service.organization.registration;

import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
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

  private final OrganizationRegistrationRepository registrationRepository;
  private final UserOwnershipService userOwnershipService;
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
}
