package pro.itfray.controller.organization;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pro.itfray.AbstractE2eTest;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.user.User;
import pro.itfray.repository.UserRepository;
import pro.itfray.repository.organization.OrganizationRegistrationRepository;

class OrganizationRegistrationControllerE2eTest extends AbstractE2eTest {

  static final String URL = "/v1/organizations/registrations";

  static final String USERNAME = "test";
  static final String PASSWORD = "test";

  static final UUID USER_UID = UUID.fromString("a4c7e2d6-e7f7-4323-8360-466f1f5c5e26");

  String token;

  @Autowired UserRepository userRepository;

  @Autowired OrganizationRegistrationRepository registrationRepository;

  @Autowired Clock clock;

  User user;

  @BeforeEach
  void setUpToken() {
    token = getToken(USERNAME, PASSWORD);
  }

  @AfterEach
  void tearDown() {
    clear();
  }

  @Test
  @DisplayName("Should submit a pending organization registration for the local user")
  void shouldSubmitOrganizationRegistration() {
    user = saveUser(USER_UID);

    given()
        .header("Authorization", "Bearer " + token)
        .contentType("application/json")
        .body(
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
            """)
        .when()
        .post(URL)
        .then()
        .statusCode(201)
        .body("id", notNullValue())
        .body("applicantUid", equalTo(USER_UID.toString()))
        .body("name", equalTo("Pool House"))
        .body("contactEmail", equalTo("pool-house@example.com"))
        .body("phoneNumber", equalTo("+1 555 12345"))
        .body("serviceStreetAddress", equalTo("10 Lake Avenue"))
        .body("serviceCity", equalTo("Minsk"))
        .body("servicePostalCode", equalTo("220000"))
        .body("serviceCountry", equalTo("Belarus"))
        .body("submittedAt", notNullValue())
        .body("status", equalTo("PENDING"));

    OrganizationRegistration registration =
        registrationRepository.findAll().stream().findFirst().orElseThrow();

    assertThat(registration.getApplicant()).isNotNull();
    assertThat(registration.getApplicant().getId()).isEqualTo(user.getId());
    assertThat(registration.getSubmittedAt()).isBefore(LocalDateTime.now(clock));
  }

  @Test
  @DisplayName("Should reject registration when the authenticated user has no local account")
  void shouldRejectRegistrationWithoutLocalUser() {
    given()
        .header("Authorization", "Bearer " + token)
        .contentType("application/json")
        .body(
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
            """)
        .when()
        .post(URL)
        .then()
        .statusCode(403);
  }

  @SuppressWarnings("SameParameterValue")
  private User saveUser(UUID uid) {
    return userRepository.saveAndFlush(User.builder().uid(uid).build());
  }

  private void clear() {
    registrationRepository.deleteAll();
    userRepository.deleteAll();
  }
}
