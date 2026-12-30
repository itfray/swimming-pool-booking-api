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
import org.springframework.security.core.context.SecurityContextHolder;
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

@ExtendWith(MockitoExtension.class)
class OrganizationRegistrationServiceImplTest {

  private static final int PENDING_LIMIT = 5;

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  @Mock OrganizationRegistrationRepository registrationRepository;
  @Mock OrganizationRepository organizationRepository;
  @Mock UserOrganizationMembershipRepository membershipRepository;

  @Mock UserOwnershipService userOwnershipService;
  @Mock OrganizationRegistrationOwnershipService ownershipService;

  Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

  OrganizationRegistrationServiceImpl service;

  @BeforeEach
  void setUpService() {
    service =
        new OrganizationRegistrationServiceImpl(
            registrationRepository,
            organizationRepository,
            membershipRepository,
            userOwnershipService,
            ownershipService,
            clock,
            PENDING_LIMIT);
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
    when(registrationRepository.saveAndFlush(any(OrganizationRegistration.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    OrganizationRegistration registration = registration("Pool House");

    OrganizationRegistration submitted = service.submit(registration);

    assertThat(submitted.getApplicant()).isSameAs(applicant);
    assertThat(submitted.getStatus()).isEqualTo(OrganizationRegistrationStatus.PENDING);
    assertThat(submitted.getSubmittedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
    verify(registrationRepository).saveAndFlush(registration);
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
    when(registrationRepository.saveAndFlush(any(OrganizationRegistration.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    OrganizationRegistration first = registration("First Pool");
    OrganizationRegistration second = registration("Second Pool");

    assertThatThrownBy(() -> service.submit(first))
        .isInstanceOf(PendingRegistrationLimitExceededException.class);
    assertThat(service.submit(second).getApplicant()).isSameAs(secondApplicant);
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("Should scope a registration page to the authenticated applicant")
  void shouldScopeRegistrationListToApplicant() {
    UUID applicantUid = UUID.randomUUID();
    when(ownershipService.getApplicantScope())
        .thenReturn(OrganizationRegistrationRepository.applicantUidEquals(applicantUid));
    Pageable pageable = PageRequest.of(0, 20);
    when(registrationRepository.findAll(any(Specification.class), eq(pageable)))
        .thenReturn(Page.empty(pageable));

    Page<OrganizationRegistration> result =
        service.getAll(OrganizationRegistrationFilter.builder().build(), pageable);

    assertThat(result).isEmpty();
    verify(registrationRepository).findAll(any(Specification.class), eq(pageable));
  }

  @Test
  @DisplayName("Should retrieve an application")
  void shouldRetrieveRegistration() {
    OrganizationRegistration registration = registration("Pool House");
    when(registrationRepository.findById(1L)).thenReturn(Optional.of(registration));

    assertThat(service.get(1L)).contains(registration);
  }

  @Test
  @DisplayName("Should return empty detail for an unknown application")
  void shouldReturnEmptyForUnknownRegistration() {
    when(registrationRepository.findById(404L)).thenReturn(Optional.empty());

    assertThat(service.get(404L)).isEmpty();
  }

  @Test
  @DisplayName("Should approve a pending registration and create an owned organization")
  void shouldApproveRegistration() {
    User applicant = User.builder().id(7L).uid(UUID.randomUUID()).build();
    OrganizationRegistration registration = registration("Pool House");
    registration.setId(1L);
    registration.setApplicant(applicant);
    registration.setDecisionReason("stale rejection reason");
    when(registrationRepository.findById(1L)).thenReturn(Optional.of(registration));
    when(organizationRepository.saveAndFlush(any(Organization.class)))
        .thenAnswer(invocation -> {
          Organization organization = invocation.getArgument(0);
          organization.setId(12L);
          return organization;
        });
    when(membershipRepository.saveAndFlush(any(UserOrganizationMembership.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(registrationRepository.save(registration)).thenReturn(registration);

    Optional<OrganizationRegistration> result =
        service.decide(1L, OrganizationRegistrationStatus.APPROVED, null);

    assertThat(result).contains(registration);
    assertThat(registration.getStatus()).isEqualTo(OrganizationRegistrationStatus.APPROVED);
    assertThat(registration.getDecisionReason()).isNull();
    verify(organizationRepository).saveAndFlush(any(Organization.class));
    verify(membershipRepository).saveAndFlush(any(UserOrganizationMembership.class));
  }

  @Test
  @DisplayName("Should reject a pending registration with a reason")
  void shouldRejectRegistrationWithReason() {
    OrganizationRegistration registration = registration("Pool House");
    registration.setId(1L);
    when(registrationRepository.findById(1L)).thenReturn(Optional.of(registration));
    when(registrationRepository.save(registration)).thenReturn(registration);

    Optional<OrganizationRegistration> result =
        service.decide(1L, OrganizationRegistrationStatus.REJECTED, "Incomplete documents");

    assertThat(result).contains(registration);
    assertThat(registration.getStatus()).isEqualTo(OrganizationRegistrationStatus.REJECTED);
    assertThat(registration.getDecisionReason()).isEqualTo("Incomplete documents");
  }

  @Test
  @DisplayName("Should reject decisions repeated on a terminal registration")
  void shouldRejectRepeatDecision() {
    OrganizationRegistration registration = registration("Pool House");
    registration.setId(1L);
    registration.setStatus(OrganizationRegistrationStatus.REJECTED);
    when(registrationRepository.findById(1L)).thenReturn(Optional.of(registration));

    assertThatThrownBy(() -> service.decide(1L, OrganizationRegistrationStatus.APPROVED, null))
        .isInstanceOf(TerminalRegistrationDecisionException.class);
  }

  @Test
  @DisplayName("Should reject an empty rejection reason")
  void shouldRejectEmptyRejectionReason() {
    OrganizationRegistration registration = registration("Pool House");
    registration.setId(1L);
    when(registrationRepository.findById(1L)).thenReturn(Optional.of(registration));

    assertThatThrownBy(() -> service.decide(1L, OrganizationRegistrationStatus.REJECTED, " "))
        .isInstanceOf(InvalidRegistrationDecisionException.class);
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
