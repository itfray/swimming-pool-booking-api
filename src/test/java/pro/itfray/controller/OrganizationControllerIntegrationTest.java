package pro.itfray.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pro.itfray.controller.OrganizationControllerIntegrationTest.MappersTestConfig;
import pro.itfray.domain.organization.Organization;
import pro.itfray.filter.AddTraceIdFilter;
import pro.itfray.mapper.organization.OrganizationFilterMapper;
import pro.itfray.mapper.organization.OrganizationPageMapper;
import pro.itfray.mapper.organization.OrganizationProfileMapper;
import pro.itfray.service.organization.OrganizationOwnershipService;
import pro.itfray.service.organization.OrganizationService;

@Import(MappersTestConfig.class)
@WebMvcTest(
    controllers = {OrganizationController.class},
    excludeFilters = {
      @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AddTraceIdFilter.class)
    })
class OrganizationControllerIntegrationTest extends AbstractWebMvcIntegrationTest {

  static final String URI = "/v1/organizations";
  static final UUID USER_UID = UUID.fromString("837d87ac-0960-4a84-b4a6-c46e8ab66bd4");

  @TestConfiguration
  static class MappersTestConfig {
    @Bean
    OrganizationPageMapper organizationPageMapper() {
      return Mappers.getMapper(OrganizationPageMapper.class);
    }

    @Bean
    OrganizationProfileMapper organizationProfileMapper() {
      return Mappers.getMapper(OrganizationProfileMapper.class);
    }

    @Bean
    OrganizationFilterMapper organizationFilterMapper() {
      return Mappers.getMapper(OrganizationFilterMapper.class);
    }
  }

  @Autowired MockMvc mockMvc;

  @MockitoBean OrganizationService service;

  @MockitoBean(name = "organizationOwnershipService")
  OrganizationOwnershipService organizationOwnershipService;

  @Nested
  @DisplayName("Get organizations")
  class GetOrganizations {

    @Test
    @DisplayName("Should return unauthorized without an authorization token")
    void shouldReturnUnauthorizedWithoutAuthToken() throws Exception {
      mockMvc.perform(get(URI)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return ok and an empty page when the user has no organizations")
    void shouldReturnOkAndEmptyPageForUserWithoutOrganizations() throws Exception {
      when(service.getAll(
              argThat(filter -> filter.getName() == null), any(Pageable.class)))
          .thenReturn(
              PageableExecutionUtils.getPage(
                  Collections.emptyList(), Pageable.unpaged(), () -> 0L));

      mockMvc
          .perform(get(URI).with(jwt()).with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath("$.content").isArray())
          .andExpect(jsonPath("$.content").isEmpty())
          .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("Should return ok and the user's organizations with profile fields")
    void shouldReturnOkAndOrganizationsWithProfileFields() throws Exception {
      Organization organization = organization("Pool House");
      List<Organization> organizations = Collections.singletonList(organization);
      when(service.getAll(
              argThat(filter -> filter.getName() == null), any(Pageable.class)))
          .thenReturn(PageableExecutionUtils.getPage(organizations, Pageable.unpaged(), () -> 1L));

      mockMvc
          .perform(get(URI).with(jwt()).with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.content.length()").value(1))
          .andExpect(jsonPath("$.content[0].id").value(organization.getId()))
          .andExpect(jsonPath("$.content[0].name").value(organization.getName()))
          .andExpect(jsonPath("$.content[0].contactEmail").value(organization.getContactEmail()))
          .andExpect(jsonPath("$.content[0].phoneNumber").value(organization.getPhoneNumber()))
          .andExpect(
              jsonPath("$.content[0].serviceStreetAddress")
                  .value(organization.getServiceStreetAddress()))
          .andExpect(jsonPath("$.content[0].serviceCity").value(organization.getServiceCity()))
          .andExpect(
              jsonPath("$.content[0].servicePostalCode").value(organization.getServicePostalCode()))
          .andExpect(
              jsonPath("$.content[0].serviceCountry").value(organization.getServiceCountry()))
          .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("Should return ok and handle a filter and a sort by the name")
    void shouldFilterAndSortOrganizationsByName() throws Exception {
      List<Organization> organizations =
          List.of(organization("Pool South"), organization("Pool North"));

      var pageable = Pageable.unpaged(Sort.by("name").descending());
      when(service.getAll(
              argThat(filter ->
                  "Pool".equals(filter.getName())),
              any(Pageable.class)))
          .thenReturn(PageableExecutionUtils.getPage(organizations, pageable, () -> 2L));

      mockMvc
          .perform(
              get(URI)
                  .queryParam("name", "Pool")
                  .queryParam("sort", "name,desc")
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.content.length()").value(2))
          .andExpect(jsonPath("$.content[0].name").value("Pool South"))
          .andExpect(jsonPath("$.content[1].name").value("Pool North"));
    }

    @Test
    @DisplayName("Should return ok and handle the organization pagination")
    void shouldPaginateOrganizations() throws Exception {
      List<Organization> organizations = Collections.singletonList(organization("Gamma Pool"));

      var pageable = Pageable.ofSize(2).withPage(1);
      when(service.getAll(argThat(filter -> filter.getName() == null), eq(pageable)))
          .thenReturn(PageableExecutionUtils.getPage(organizations, pageable, () -> 3L));

      mockMvc
          .perform(
              get(URI)
                  .queryParam("page", "1")
                  .queryParam("size", "2")
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.content.length()").value(1))
          .andExpect(jsonPath("$.content[0].name").value("Gamma Pool"))
          .andExpect(jsonPath("$.number").value(1))
          .andExpect(jsonPath("$.size").value(2))
          .andExpect(jsonPath("$.totalElements").value(3))
          .andExpect(jsonPath("$.totalPages").value(2));
    }
  }

  @Nested
  @DisplayName("Get organization")
  class GetOrganization {

    @Test
    @DisplayName("Should return not found for a missing organization")
    void shouldReturnNotFoundForMissingOrganization() throws Exception {
      when(organizationOwnershipService.isOwner(99L)).thenReturn(true);
      when(service.get(99L)).thenReturn(Optional.empty());

      mockMvc
          .perform(
              get(URI + "/99").with(jwt()))
          .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should return forbidden for an inaccessible organization")
    void shouldReturnForbiddenForInaccessibleOrganization() throws Exception {
      when(organizationOwnershipService.isOwner(1L)).thenReturn(false);

      mockMvc
          .perform(get(URI + "/1").with(jwt()).with(user(USER_UID.toString())))
          .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return the organization profile for an authorized representative")
    void shouldReturnOrganizationProfileForAuthorizedRepresentative() throws Exception {
      Organization organization = organization("Pool House");
      when(organizationOwnershipService.isOwner(Objects.requireNonNull(organization.getId())))
          .thenReturn(true);
      when(service.get(Objects.requireNonNull(organization.getId())))
          .thenReturn(Optional.of(organization));

      mockMvc
          .perform(
              get(URI + "/" + organization.getId()).with(jwt()).with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.id").value(organization.getId()))
          .andExpect(jsonPath("$.name").value(organization.getName()))
          .andExpect(jsonPath("$.contactEmail").value(organization.getContactEmail()))
          .andExpect(jsonPath("$.phoneNumber").value(organization.getPhoneNumber()))
          .andExpect(
              jsonPath("$.serviceStreetAddress").value(organization.getServiceStreetAddress()))
          .andExpect(jsonPath("$.serviceCity").value(organization.getServiceCity()))
          .andExpect(jsonPath("$.servicePostalCode").value(organization.getServicePostalCode()))
          .andExpect(jsonPath("$.serviceCountry").value(organization.getServiceCountry()));
    }
  }

  private static Organization organization(String name) {
    return Organization.builder()
        .id((long) (name.hashCode() & 0xffff))
        .name(name)
        .contactEmail("pool-house@example.com")
        .phoneNumber("+1 555 12345")
        .serviceStreetAddress("10 Lake Avenue")
        .serviceCity("Minsk")
        .servicePostalCode("220000")
        .serviceCountry("Belarus")
        .build();
  }
}
