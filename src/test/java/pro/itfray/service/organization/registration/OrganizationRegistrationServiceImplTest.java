package pro.itfray.service.organization.registration;

import static org.assertj.core.api.Assertions.assertThat;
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
import pro.itfray.repository.organization.OrganizationRegistrationRepository;
import pro.itfray.service.user.UserOwnershipService;

@ExtendWith(MockitoExtension.class)
class OrganizationRegistrationServiceImplTest {

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  @Mock OrganizationRegistrationRepository registrationRepository;

  @Mock UserOwnershipService userOwnershipService;

  Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

  OrganizationRegistrationServiceImpl service;

  @BeforeEach
  void setUpService() {
    service =
        new OrganizationRegistrationServiceImpl(
            registrationRepository, userOwnershipService, clock);
  }

  @Test
  @DisplayName("Should persist a pending application for the current local user")
  void shouldSubmitRegistrationForCurrentUser() {
    User applicant = User.builder().uid(UUID.randomUUID()).build();
    when(userOwnershipService.getCurrentUser()).thenReturn(applicant);
    when(registrationRepository.save(any(OrganizationRegistration.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    OrganizationRegistration registration =
        OrganizationRegistration.builder()
            .name("Pool House")
            .contactEmail("contact@example.com")
            .phoneNumber("+1 555 12345")
            .serviceStreetAddress("10 Lake Avenue")
            .serviceCity("Minsk")
            .servicePostalCode("220000")
            .serviceCountry("Belarus")
            .build();

    OrganizationRegistration submitted = service.submit(registration);

    assertThat(submitted.getApplicant()).isSameAs(applicant);
    assertThat(submitted.getStatus()).isEqualTo(OrganizationRegistrationStatus.PENDING);
    assertThat(submitted.getSubmittedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
    verify(registrationRepository).save(registration);
  }
}
