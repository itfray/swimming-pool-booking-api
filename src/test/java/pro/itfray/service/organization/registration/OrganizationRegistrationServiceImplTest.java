package pro.itfray.service.organization.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;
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

  @AfterEach
  void clearAuthentication() {
    SecurityContextHolder.clearContext();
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

  @Test
  @DisplayName("Should scope a registration page to the authenticated applicant")
  void shouldScopeRegistrationListToApplicant() {
    UUID applicantUid = UUID.randomUUID();
    User applicant = User.builder().uid(applicantUid).build();
    setAuthentication(applicantUid.toString(), "ROLE_USER");
    when(userOwnershipService.getCurrentUser()).thenReturn(applicant);
    Pageable pageable = PageRequest.of(0, 20);
    when(registrationRepository.findAll(any(Specification.class), eq(pageable)))
        .thenReturn(Page.empty(pageable));

    Page<OrganizationRegistration> result =
        service.getAll(OrganizationRegistrationFilter.builder().build(), pageable);

    assertThat(result).isEmpty();
    verify(registrationRepository).findAll(any(Specification.class), eq(pageable));
  }

  @Test
  @DisplayName("Should allow administrators to retrieve registration applications across applicants")
  void shouldUnscopeRegistrationListForAdministrator() {
    setAuthentication(UUID.randomUUID().toString(), "ROLE_ADMIN");
    Pageable pageable = PageRequest.of(0, 20);
    when(registrationRepository.findAll(any(Specification.class), eq(pageable)))
        .thenReturn(Page.empty(pageable));

    Page<OrganizationRegistration> result =
        service.getAll(OrganizationRegistrationFilter.builder().build(), pageable);

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("Should retrieve an application for its owning applicant")
  void shouldRetrieveOwnedRegistration() {
    UUID applicantUid = UUID.randomUUID();
    setAuthentication(applicantUid.toString(), "ROLE_USER");
    User applicant = User.builder().uid(applicantUid).build();
    OrganizationRegistration registration = registration("Pool House");
    registration.setApplicant(applicant);
    when(userOwnershipService.getCurrentUser()).thenReturn(applicant);
    when(registrationRepository.findById(1L)).thenReturn(Optional.of(registration));

    assertThat(service.get(1L)).contains(registration);
  }

  @Test
  @DisplayName("Should deny an applicant detail request for another applicant")
  void shouldDenyForeignRegistrationDetail() {
    UUID callerUid = UUID.randomUUID();
    UUID ownerUid = UUID.randomUUID();
    setAuthentication(callerUid.toString(), "ROLE_USER");
    User caller = User.builder().uid(callerUid).build();
    OrganizationRegistration registration = registration("Pool House");
    registration.setApplicant(User.builder().uid(ownerUid).build());
    when(userOwnershipService.getCurrentUser()).thenReturn(caller);
    when(registrationRepository.findById(1L)).thenReturn(Optional.of(registration));

    assertThatThrownBy(() -> service.get(1L))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  @DisplayName("Should return empty detail for an unknown application")
  void shouldReturnEmptyForUnknownRegistration() {
    setAuthentication(UUID.randomUUID().toString(), "ROLE_USER");
    when(registrationRepository.findById(404L)).thenReturn(Optional.empty());

    assertThat(service.get(404L)).isEmpty();
  }

  private static void setAuthentication(String name, String authority) {
    Authentication authentication =
        new UsernamePasswordAuthenticationToken(
            name, "n/a", List.of(new SimpleGrantedAuthority(authority)));
    SecurityContextHolder.getContext().setAuthentication(authentication);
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
