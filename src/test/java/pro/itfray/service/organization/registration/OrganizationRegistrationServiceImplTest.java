package pro.itfray.service.organization.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.repository.UserRepository;
import pro.itfray.repository.organization.OrganizationRegistrationRepository;
import pro.itfray.service.user.UserOwnershipService;

@ExtendWith(MockitoExtension.class)
class OrganizationRegistrationServiceImplTest {

  private static final int PENDING_LIMIT = 5;

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  @Mock OrganizationRegistrationRepository registrationRepository;

  @Mock UserOwnershipService userOwnershipService;
  @Mock UserRepository userRepository;

  Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

  OrganizationRegistrationServiceImpl service;

  @BeforeEach
  void setUpService() {
    service =
        new OrganizationRegistrationServiceImpl(
            registrationRepository, userOwnershipService, clock, PENDING_LIMIT);
  }

  @Test
  @DisplayName("Should persist a pending application for the current local user")
  void shouldSubmitRegistrationForCurrentUser() {
    User applicant = User.builder().uid(UUID.randomUUID()).build();
    when(userOwnershipService.getCurrentUser()).thenReturn(applicant);
    when(registrationRepository.countByApplicantAndStatus(
            applicant, OrganizationRegistrationStatus.PENDING))
        .thenReturn(0L);
    when(registrationRepository.save(any(OrganizationRegistration.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    OrganizationRegistration registration = registration("Pool House");

    OrganizationRegistration submitted = service.submit(registration);

    assertThat(submitted.getApplicant()).isSameAs(applicant);
    assertThat(submitted.getStatus()).isEqualTo(OrganizationRegistrationStatus.PENDING);
    assertThat(submitted.getSubmittedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
    verify(registrationRepository).save(registration);
  }

  @Test
  @DisplayName("Should reject submission when the applicant is at the pending limit")
  void shouldRejectSubmissionAtPendingLimit() {
    User applicant = User.builder().uid(UUID.randomUUID()).build();
    when(userOwnershipService.getCurrentUser()).thenReturn(applicant);
    when(registrationRepository.countByApplicantAndStatus(
            applicant, OrganizationRegistrationStatus.PENDING))
        .thenReturn((long) PENDING_LIMIT);
    OrganizationRegistration registration = registration("Pool House");

    assertThatThrownBy(() -> service.submit(registration))
        .isInstanceOf(PendingRegistrationLimitExceededException.class);
  }

  @Test
  @DisplayName("Should count pending applications independently for each applicant")
  void shouldCountPendingApplicationsIndependently() {
    User firstApplicant = User.builder().uid(UUID.randomUUID()).build();
    User secondApplicant = User.builder().uid(UUID.randomUUID()).build();
    when(userOwnershipService.getCurrentUser()).thenReturn(firstApplicant, secondApplicant);
    when(registrationRepository.countByApplicantAndStatus(
            firstApplicant, OrganizationRegistrationStatus.PENDING))
        .thenReturn(5L);
    when(registrationRepository.countByApplicantAndStatus(
            secondApplicant, OrganizationRegistrationStatus.PENDING))
        .thenReturn(0L);
    when(registrationRepository.save(any(OrganizationRegistration.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    OrganizationRegistration first = registration("First Pool");
    OrganizationRegistration second = registration("Second Pool");

    assertThatThrownBy(() -> service.submit(first))
        .isInstanceOf(PendingRegistrationLimitExceededException.class);
    assertThat(service.submit(second).getApplicant()).isSameAs(secondApplicant);
  }

  private static OrganizationRegistration registration(String name) {
    return OrganizationRegistration.builder()
        .name(name)
        .contactEmail("contact@example.com")
        .phoneNumber("+1 555 12345")
        .serviceStreetAddress("10 Lake Avenue")
        .serviceCity("Minsk")
        .servicePostalCode("220000")
        .serviceCountry("Belarus")
        .build();
  }
}
