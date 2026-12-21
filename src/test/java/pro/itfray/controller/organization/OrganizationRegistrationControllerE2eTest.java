package pro.itfray.controller.organization;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.response.Response;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import lombok.SneakyThrows;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import pro.itfray.AbstractE2eTest;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.repository.UserRepository;
import pro.itfray.repository.organization.OrganizationRegistrationRepository;

class OrganizationRegistrationControllerE2eTest extends AbstractE2eTest {

  static final String URL = "/v1/organizations/registrations";

  static final String USERNAME = "test";
  static final String PASSWORD = "test";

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
        .body(VALID_REQUEST)
        .when()
        .post(URL)
        .then()
        .statusCode(403);
  }

  @Test
  @DisplayName("Should reject the sixth pending registration for the same applicant")
  void shouldEnforcePendingLimit() {
    user = saveUser(USER_UID);

    for (int submission = 0; submission < 5; submission++) {
      given()
          .header("Authorization", "Bearer " + token)
          .contentType("application/json")
          .body(VALID_REQUEST)
          .when()
          .post(URL)
          .then()
          .statusCode(HttpStatus.CREATED.value());
    }

    given()
        .header("Authorization", "Bearer " + token)
        .contentType("application/json")
        .body(VALID_REQUEST)
        .when()
        .post(URL)
        .then()
        .statusCode(HttpStatus.CONFLICT.value());
  }

  @Test
  @SneakyThrows
  @DisplayName("Should reject the concurrent registration for the same applicant")
  void shouldEnforceDefaultPendingLimit() {
    user = saveUser(USER_UID);

    final var responseStatusCount = new ConcurrentHashMap<Integer, Integer>();
    ExecutorService executorService = Executors.newFixedThreadPool(6);
    final var latch = new CountDownLatch(6);

    IntStream.rangeClosed(1, 6)
        .forEach(i ->
            executorService.execute(() -> {
              Response response =
                  given()
                      .header("Authorization", "Bearer " + token)
                      .contentType("application/json")
                      .body(VALID_REQUEST)
                      .when()
                      .post(URL);

              int statusCode = response.getStatusCode();
              responseStatusCount.merge(statusCode, 1, Integer::sum);
              latch.countDown();
            }));

    latch.await();
    executorService.shutdown();

    assertThat(responseStatusCount)
        .hasSizeGreaterThan(1)
        .containsKey(HttpStatus.CREATED.value())
        .containsKey(HttpStatus.LOCKED.value());

    assertThat(
            registrationRepository.countByApplicantAndStatus(
                user, OrganizationRegistrationStatus.PENDING))
        .as("Concurrent submissions cannot bypass the limit")
        .isLessThanOrEqualTo(5);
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
