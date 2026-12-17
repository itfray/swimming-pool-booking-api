package pro.itfray.mapper.organization;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.dto.OrganizationRegistrationDto;
import pro.itfray.dto.OrganizationRegistrationRequestDto;

class OrganizationRegistrationMapperTest {

  private static final UUID APPLICANT_UID = UUID.fromString("a4c7e2d6-e7f7-4323-8360-466f1f5c5e26");

  private final OrganizationRegistrationMapper mapper =
      Mappers.getMapper(OrganizationRegistrationMapper.class);

  @Test
  @DisplayName("Should map the organization profile request to a new application")
  void shouldMapRequestToEntity() {
    OrganizationRegistrationRequestDto request =
        new OrganizationRegistrationRequestDto(
            "Pool House",
            "contact@example.com",
            "+1 555 12345",
            "10 Lake Avenue",
            "Minsk",
            "220000",
            "Belarus");

    OrganizationRegistration registration = mapper.toEntity(request);

    assertThat(registration.getId()).isNull();
    assertThat(registration.getApplicant()).isNull();
    assertThat(registration.getName()).isEqualTo("Pool House");
    assertThat(registration.getContactEmail()).isEqualTo("contact@example.com");
    assertThat(registration.getStatus()).isEqualTo(OrganizationRegistrationStatus.PENDING);
    assertThat(mapper.toEntity(null)).isNotNull();
  }

  @Test
  @DisplayName("Should map an application to a DTO with its UTC timestamp")
  void shouldMapEntityToDto() {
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

    OrganizationRegistrationDto dto = mapper.toDto(registration);

    assertThat(dto.getId()).isEqualTo(1L);
    assertThat(dto.getApplicantUid()).isEqualTo(APPLICANT_UID);
    assertThat(dto.getStatus()).isEqualTo(OrganizationRegistrationDto.StatusEnum.PENDING);
    assertThat(dto.getSubmittedAt()).isEqualTo(Instant.parse("2026-12-16T10:00:00Z"));
    assertThat(mapper.toDto(null)).isNotNull();
  }
}
