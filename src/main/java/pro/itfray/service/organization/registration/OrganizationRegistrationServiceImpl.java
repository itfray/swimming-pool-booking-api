package pro.itfray.service.organization.registration;

import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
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

  @Override
  @Transactional
  public OrganizationRegistration submit(OrganizationRegistration registration) {
    registration.setApplicant(userOwnershipService.getCurrentUser());
    registration.setSubmittedAt(LocalDateTime.now(clock));
    return registrationRepository.save(registration);
  }
}
