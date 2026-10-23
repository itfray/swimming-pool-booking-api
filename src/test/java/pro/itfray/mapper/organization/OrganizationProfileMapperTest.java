package pro.itfray.mapper.organization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import pro.itfray.domain.organization.Organization;
import pro.itfray.dto.OrganizationProfileDto;

class OrganizationProfileMapperTest {

  OrganizationProfileMapper mapper = Mappers.getMapper(OrganizationProfileMapper.class);

  @Test
  @DisplayName("Should map organization profile and profile list")
  void shouldMapOrganizationProfiles() {
    Organization organization =
        Organization.builder()
            .id(1L)
            .name("Pool House")
            .contactEmail("pool@example.com")
            .phoneNumber("+1")
            .serviceStreetAddress("10 Lake Avenue")
            .serviceCity("Minsk")
            .servicePostalCode("220000")
            .serviceCountry("Belarus")
            .build();

    OrganizationProfileDto dto = mapper.toDto(organization);

    assertThat(dto.getId()).isEqualTo(1L);
    assertThat(dto.getName()).isEqualTo("Pool House");
    assertThat(dto.getContactEmail()).isEqualTo("pool@example.com");
    assertThat(dto.getPhoneNumber()).isEqualTo("+1");
    assertThat(dto.getServiceStreetAddress()).isEqualTo("10 Lake Avenue");
    assertThat(dto.getServiceCity()).isEqualTo("Minsk");
    assertThat(dto.getServicePostalCode()).isEqualTo("220000");
    assertThat(dto.getServiceCountry()).isEqualTo("Belarus");
  }

  @Test
  @DisplayName("Should return an empty profile DTO when the organization is null")
  void shouldReturnEmptyProfileWhenOrganizationIsNull() {
    OrganizationProfileDto dto = mapper.toDto(null);

    assertThat(dto).isNotNull();
    assertThat(dto.getId()).isNull();
    assertThat(dto.getName()).isNull();
    assertThat(dto.getContactEmail()).isNull();
    assertThat(dto.getPhoneNumber()).isNull();
    assertThat(dto.getServiceStreetAddress()).isNull();
    assertThat(dto.getServiceCity()).isNull();
    assertThat(dto.getServicePostalCode()).isNull();
    assertThat(dto.getServiceCountry()).isNull();
  }
}
