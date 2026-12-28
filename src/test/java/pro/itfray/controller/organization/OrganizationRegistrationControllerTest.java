package pro.itfray.controller.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationFilter;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.dto.OrganizationRegistrationDecisionDto;
import pro.itfray.dto.OrganizationRegistrationDto;
import pro.itfray.dto.OrganizationRegistrationRequestDto;
import pro.itfray.mapper.organization.OrganizationRegistrationFilterMapper;
import pro.itfray.mapper.organization.OrganizationRegistrationMapper;
import pro.itfray.mapper.organization.OrganizationRegistrationPageMapper;
import pro.itfray.service.organization.registration.OrganizationRegistrationService;

@ExtendWith(MockitoExtension.class)
class OrganizationRegistrationControllerTest {

  private static final UUID APPLICANT_UID = UUID.fromString("a4c7e2d6-e7f7-4323-8360-466f1f5c5e26");

  @Mock OrganizationRegistrationService service;

  OrganizationRegistrationController controller;

  @BeforeEach
  void setUp() {
    OrganizationRegistrationMapper mapper = Mappers.getMapper(OrganizationRegistrationMapper.class);
    OrganizationRegistrationFilterMapper filterMapper =
        Mappers.getMapper(OrganizationRegistrationFilterMapper.class);
    OrganizationRegistrationPageMapper pageMapper =
        Mappers.getMapper(OrganizationRegistrationPageMapper.class);
    controller = new OrganizationRegistrationController(mapper, filterMapper, pageMapper, service);
  }

  @Test
  @DisplayName("Should return created response with mapped application")
  void shouldSubmitRegistration() {
    OrganizationRegistrationRequestDto request =
        new OrganizationRegistrationRequestDto(
            "Pool House",
            "contact@example.com",
            "+1 555 12345",
            "10 Lake Avenue",
            "Minsk",
            "220000",
            "Belarus");
    OrganizationRegistration registration =
        OrganizationRegistration.builder()
            .id(1L)
            .applicant(User.builder().uid(APPLICANT_UID).build())
            .name("Pool House")
            .contactEmail("contact@example.com")
            .phoneNumber("+1 555 12345")
            .serviceStreetAddress("10 Lake Avenue")
            .serviceCity("Minsk")
            .servicePostalCode("220000")
            .serviceCountry("Belarus")
            .status(OrganizationRegistrationStatus.PENDING)
            .submittedAt(LocalDateTime.parse("2026-12-16T10:00:00"))
            .build();
    when(service.submit(any())).thenReturn(registration);

    ResponseEntity<OrganizationRegistrationDto> response =
        controller.submitOrganizationRegistration(request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getId()).isEqualTo(1L);
    assertThat(response.getBody().getApplicantUid()).isEqualTo(APPLICANT_UID);
    verify(service).submit(argThat(submitted -> "Pool House".equals(submitted.getName())));
  }

  @Test
  @DisplayName("Should return a mapped registration page")
  void shouldGetRegistrations() {
    OrganizationRegistration registration = registration();
    when(service.getAll(any(OrganizationRegistrationFilter.class), any()))
        .thenReturn(new PageImpl<>(List.of(registration), PageRequest.of(0, 20), 1));

    var response = controller.getOrganizationRegistrations(null, PageRequest.of(0, 20));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getContent()).hasSize(1);
  }

  @Test
  @DisplayName("Should return a mapped registration detail")
  void shouldGetRegistration() {
    when(service.get(1L)).thenReturn(Optional.of(registration()));

    ResponseEntity<OrganizationRegistrationDto> response =
        controller.getOrganizationRegistration(1L);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
  }

  @Test
  @DisplayName("Should return not found for an unknown registration")
  void shouldGetUnknownRegistration() {
    when(service.get(404L)).thenReturn(Optional.empty());

    ResponseEntity<OrganizationRegistrationDto> response =
        controller.getOrganizationRegistration(404L);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  @DisplayName("Should return a mapped terminal decision")
  void shouldDecideRegistration() {
    OrganizationRegistration registration = registration();
    registration.setStatus(OrganizationRegistrationStatus.APPROVED);
    when(service.decide(1L, OrganizationRegistrationStatus.APPROVED, null))
        .thenReturn(Optional.of(registration));
    OrganizationRegistrationDecisionDto decision =
        new OrganizationRegistrationDecisionDto(
            OrganizationRegistrationDecisionDto.StatusEnum.APPROVED);

    ResponseEntity<OrganizationRegistrationDto> response =
        controller.decideOrganizationRegistration(1L, decision);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getStatus().getValue()).isEqualTo("APPROVED");
  }

  private static OrganizationRegistration registration() {
    return OrganizationRegistration.builder()
        .id(1L)
        .applicant(User.builder().uid(APPLICANT_UID).build())
        .name("Pool House")
        .contactEmail("contact@example.com")
        .phoneNumber("+1 555 12345")
        .serviceStreetAddress("10 Lake Avenue")
        .serviceCity("Minsk")
        .servicePostalCode("220000")
        .serviceCountry("Belarus")
        .status(OrganizationRegistrationStatus.PENDING)
        .submittedAt(LocalDateTime.parse("2026-12-16T10:00:00"))
        .build();
  }
}
