package pro.itfray.controller.organization;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pro.itfray.controller.AbstractWebMvcIntegrationTest;
import pro.itfray.controller.organization.OrganizationRegistrationControllerIntegrationTest.MappersTestConfig;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.exception.organization.registration.RegistrationDuringCreationException;
import pro.itfray.filter.AddTraceIdFilter;
import pro.itfray.mapper.organization.OrganizationRegistrationMapper;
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
      when(service.submit(any()))
          .thenThrow(new RegistrationDuringCreationException(new IllegalStateException()));

      mockMvc
          .perform(
              post(URI)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(VALID_REQUEST)
                  .with(jwt())
                  .with(user(USER_UID.toString())))
          .andExpect(status().isLocked())
          .andExpect(jsonPath("$.timestamp").isNotEmpty())
          .andExpect(
              jsonPath("$.error")
                  .value(
                      "The applicant is creating many concurrent applications in the same time"))
          .andExpect(jsonPath("$.path").value(URI))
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
                      VALID_REQUEST.replace(
                          "\"serviceCity\": \"Minsk\"", "\"serviceCity\": \"\""))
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
