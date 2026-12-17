package pro.itfray.controller.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.OrganizationFilter;
import pro.itfray.dto.OrganizationFilterDto;
import pro.itfray.dto.OrganizationPageDto;
import pro.itfray.dto.OrganizationProfileDto;
import pro.itfray.mapper.organization.OrganizationFilterMapper;
import pro.itfray.mapper.organization.OrganizationPageMapper;
import pro.itfray.mapper.organization.OrganizationProfileMapper;
import pro.itfray.service.organization.OrganizationService;

@ExtendWith(MockitoExtension.class)
class OrganizationControllerTest {

  private static final long ORGANIZATION_ID = 1L;

  @Mock OrganizationFilterMapper filterMapper;

  @Mock OrganizationPageMapper pageMapper;

  @Mock OrganizationService service;

  @Mock OrganizationProfileMapper profileMapper;

  @InjectMocks OrganizationController controller;

  @Nested
  @DisplayName("Get organizations")
  class GetOrganizations {

    @Test
    @DisplayName("Should return ok and the user's organizations")
    void shouldReturnOkAndOrganizations() {
      OrganizationFilterDto filterDto = new OrganizationFilterDto().name("Pool");
      OrganizationFilter filter = OrganizationFilter.builder().name("Pool").build();
      PageRequest pageable = PageRequest.of(0, 10);
      Organization organization =
          Organization.builder().id(ORGANIZATION_ID).name("Pool House").build();
      OrganizationProfileDto profile = new OrganizationProfileDto();
      when(filterMapper.toEntity(filterDto)).thenReturn(filter);
      when(service.getAll(filter, pageable)).thenReturn(new PageImpl<>(List.of(organization)));
      when(profileMapper.toDto(organization)).thenReturn(profile);
      // noinspection unchecked
      when(pageMapper.toDto(any(Page.class)))
          .thenReturn(new OrganizationPageDto().content(List.of(profile)));

      ResponseEntity<OrganizationPageDto> response =
          controller.getOrganizations(filterDto, pageable);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody()).isNotNull();
      assertThat(response.getBody().getContent()).containsExactly(profile);
      verify(service).getAll(filter, pageable);
    }
  }

  @Nested
  @DisplayName("Get organization")
  class GetOrganization {
    @Test
    @DisplayName("Should return the organization profile by id")
    void shouldReturnOrganizationProfileById() {
      Organization organization = Organization.builder().id(ORGANIZATION_ID).build();
      OrganizationProfileDto profile = new OrganizationProfileDto();
      when(service.get(ORGANIZATION_ID)).thenReturn(Optional.of(organization));
      when(profileMapper.toDto(organization)).thenReturn(profile);

      ResponseEntity<OrganizationProfileDto> response = controller.getOrganization(ORGANIZATION_ID);

      assertThat(response.getBody()).isEqualTo(profile);
    }
  }
}
