package pro.itfray.controller.organization;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.Collections;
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
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pro.itfray.controller.AbstractWebMvcIntegrationTest;
import pro.itfray.controller.organization.OrganizationRegistrationControllerIntegrationTest.MappersTestConfig;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.filter.AddTraceIdFilter;
import pro.itfray.mapper.organization.OrganizationRegistrationFilterMapper;
import pro.itfray.mapper.organization.OrganizationRegistrationMapper;
import pro.itfray.mapper.organization.OrganizationRegistrationPageMapper;
import pro.itfray.service.organization.registration.OrganizationRegistrationService;

@Import(MappersTestConfig.class)
@WebMvcTest(
    controllers = {OrganizationRegistrationController.class},
    excludeFilters = {
      @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AddTraceIdFilter.class)
    })
class OrganizationRegistrationControllerIntegrationTest extends AbstractWebMvcIntegrationTest {

  static final String URI = "/v1/organizations/registrations";
  static final UUID USER_UID = UUID.fromString("a4c7e2d6-e7f7-4323-8360-466f1f5c5e26");

  static final String VALID_REQUEST =
      """
      {
        "name": "Pool House",
        "contactEmail": "pool-house@example.com",
        "phoneNumber": "+1 555 12345",
        "serviceStreetAddress": "10 Lake Avenue",
        "serviceCity": "Minsk",
        "servicePostalCode": "220000",
        "serviceCountry": "Belarus"
      }
      """;

  @TestConfiguration
  static class MappersTestConfig {
    @Bean
    OrganizationRegistrationMapper organizationRegistrationMapper() {
      return Mappers.getMapper(OrganizationRegistrationMapper.class);
    }

    @Bean
    OrganizationRegistrationFilterMapper organizationRegistrationFilterMapper() {
      return Mappers.getMapper(OrganizationRegistrationFilterMapper.class);
    }

    @Bean
    OrganizationRegistrationPageMapper organizationRegistrationPageMapper() {
      return Mappers.getMapper(OrganizationRegistrationPageMapper.class);
    }
  }

  @Autowired MockMvc mockMvc;

  @MockitoBean OrganizationRegistrationService service;

  @Nested
  @DisplayName("Submit organization registration")
  class SubmitOrganizationRegistration {

    @Test
    @DisplayName("Should return unauthorized without an authorization token")
    void shouldReturnUnauthorizedWithoutAuthToken() throws Exception {
      mockMvc
          .perform(post(URI).contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
          .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should submit a pending registration and return the registration profile")
    void shouldSubmitPendingRegistration() throws Exception {
      OrganizationRegistration registration = registration();
      when(service.submit(
              argThat(
                  registrationSubmission -> "Pool House".equals(registrationSubmission.getName()))))
          .thenReturn(registration);

      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(VALID_REQUEST)
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isCreated())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath("$.id").value(registration.getId()))
          .andExpect(jsonPath("$.applicantUid").value(USER_UID.toString()))
          .andExpect(jsonPath("$.name").value(registration.getName()))
          .andExpect(jsonPath("$.contactEmail").value(registration.getContactEmail()))
          .andExpect(jsonPath("$.phoneNumber").value(registration.getPhoneNumber()))
          .andExpect(
              jsonPath("$.serviceStreetAddress").value(registration.getServiceStreetAddress()))
          .andExpect(jsonPath("$.serviceCity").value(registration.getServiceCity()))
          .andExpect(jsonPath("$.servicePostalCode").value(registration.getServicePostalCode()))
          .andExpect(jsonPath("$.serviceCountry").value(registration.getServiceCountry()))
          .andExpect(jsonPath("$.status").value("PENDING"))
          .andExpect(jsonPath("$.submittedAt").isNotEmpty());
    }

    @Test
    @DisplayName("Should return bad request when required fields are missing")
    void shouldReturnBadRequestForMissingFields() throws Exception {
      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{}")
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return bad request when the contact email is invalid")
    void shouldReturnBadRequestForInvalidEmail() throws Exception {
      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      VALID_REQUEST.replace(
                          "\"contactEmail\": \"pool-house@example.com\"",
                          "\"contactEmail\": \"not-an-email\""))
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return bad request when a field exceeds its maximum length")
    void shouldReturnBadRequestForFieldLengthExceeded() throws Exception {
      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(VALID_REQUEST.replace("Pool House", "P".repeat(256)))
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return bad request when a required field is empty")
    void shouldReturnBadRequestForEmptyRequiredField() throws Exception {
      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(VALID_REQUEST.replace("Pool House", ""))
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return the pending registration limit error response")
    void shouldReturnPendingRegistrationLimitError() throws Exception {
      when(service.submit(any())).thenThrow(new PendingRegistrationLimitExceededException());

      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(VALID_REQUEST)
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isConflict())
          .andExpect(jsonPath("$.timestamp").isNotEmpty())
          .andExpect(
              jsonPath("$.error")
                  .value("The applicant has reached the pending organization registration limit"))
          .andExpect(jsonPath("$.path").value(URI))
          .andExpect(jsonPath("$.fields").doesNotExist());
    }

    @Test
    @DisplayName("Should return the concurrent registration error response")
    void shouldReturnRegistrationDuringCreationError() throws Exception {
      when(service.submit(any())).thenThrow(new CannotAcquireLockException(null));

      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(VALID_REQUEST)
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isLocked())
          .andExpect(jsonPath("$.fields").doesNotExist());
    }

    @Test
    @DisplayName("Should return validation errors grouped by field")
    void shouldReturnValidationErrorsGroupedByField() throws Exception {
      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      VALID_REQUEST.replace("\"serviceCity\": \"Minsk\"", "\"serviceCity\": \"\""))
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.timestamp").isNotEmpty())
          .andExpect(jsonPath("$.error").value("Validation failed"))
          .andExpect(jsonPath("$.path").value(URI))
          .andExpect(jsonPath("$.fields.length()").value(1))
          .andExpect(jsonPath("$.fields[0].name").value("serviceCity"))
          .andExpect(
              jsonPath("$.fields[0].errors")
                  .value(
                      containsInAnyOrder(
                          "must match \".*\\S.*\"", "size must be between 1 and 128")));
    }
  }

  @Nested
  @DisplayName("Get organization registrations")
  class GetOrganizationRegistrations {

    @Test
    @DisplayName("Should return unauthorized without an authorization token")
    void shouldReturnUnauthorizedWithoutAuthToken() throws Exception {
      mockMvc.perform(get(URI)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return a filtered and paginated registration page")
    void shouldReturnRegistrationPage() throws Exception {
      Pageable pageable = PageRequest.of(1, 2);
      when(service.getAll(argThat(filter -> "Pool".equals(filter.getName())), any(Pageable.class)))
          .thenReturn(
              PageableExecutionUtils.getPage(
                  Collections.singletonList(registration()), pageable, () -> 3L));

      mockMvc
          .perform(
              get(URI)
                  .queryParam("name", "Pool")
                  .queryParam("page", "1")
                  .queryParam("size", "2")
                  .queryParam("sort", "submittedAt,desc")
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.content.length()").value(1))
          .andExpect(jsonPath("$.content[0].applicantUid").value(USER_UID.toString()))
          .andExpect(jsonPath("$.content[0].name").value("Pool House"))
          .andExpect(jsonPath("$.number").value(1))
          .andExpect(jsonPath("$.size").value(2))
          .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    @DisplayName("Should return an owned registration application")
    void shouldReturnOwnedRegistration() throws Exception {
      when(service.get(1L)).thenReturn(Optional.of(registration()));

      mockMvc
          .perform(get(URI + "/1").with(jwt()).with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.id").value(1L))
          .andExpect(jsonPath("$.applicantUid").value(USER_UID.toString()))
          .andExpect(jsonPath("$.name").value("Pool House"));
    }

    @Test
    @DisplayName("Should return forbidden for another applicant's registration")
    void shouldReturnForbiddenForForeignRegistration() throws Exception {
      when(service.get(1L))
          .thenThrow(new AccessDeniedException("Another applicant's registration"));

      mockMvc
          .perform(get(URI + "/1").with(jwt()).with(user(USER_UID.toString())))
          .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return not found for an unknown registration")
    void shouldReturnNotFoundForUnknownRegistration() throws Exception {
      when(service.get(404L)).thenReturn(Optional.empty());

      mockMvc
          .perform(get(URI + "/404").with(jwt()).with(user(USER_UID.toString())))
          .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should decide a registration")
    void shouldDecideRegistration() throws Exception {
      OrganizationRegistration registration = registration();
      registration.setStatus(OrganizationRegistrationStatus.APPROVED);
      when(service.decide(1L, OrganizationRegistrationStatus.APPROVED, null))
          .thenReturn(Optional.of(registration));

      mockMvc
          .perform(
              patch(URI + "/1")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"status\":\"APPROVED\"}")
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.id").value(1L))
          .andExpect(jsonPath("$.status").value("APPROVED"));
    }
  }

  private static OrganizationRegistration registration() {
    return OrganizationRegistration.builder()
        .id(1L)
        .applicant(User.builder().uid(USER_UID).build())
        .name("Pool House")
        .contactEmail("pool-house@example.com")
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
