package pro.itfray.controller.organization;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.response.Response;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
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
import pro.itfray.repository.organization.OrganizationRepository;
import pro.itfray.repository.organization.UserOrganizationMembershipRepository;

class OrganizationRegistrationControllerE2eTest extends AbstractE2eTest {

  static final String URL = "/v1/organizations/registrations";

  static final String USERNAME = "test";
  static final String ADMIN_USERNAME = "admin";
  static final String PASSWORD = "test";
  static final String ADMIN_PASSWORD = "test";

  static final UUID USER_UID = UUID.fromString("a4c7e2d6-e7f7-4323-8360-466f1f5c5e26");
  static final UUID OTHER_USER_UID = UUID.fromString("3a7e327c-b2b4-4894-9cd3-16426b25e970");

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
  @Autowired OrganizationRepository organizationRepository;
  @Autowired UserOrganizationMembershipRepository membershipRepository;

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
  @DisplayName("Should list only applications owned by the authenticated applicant")
  void shouldListOnlyOwnedApplications() {
    user = saveUser(USER_UID);
    User otherUser = saveUser(OTHER_USER_UID);
    saveRegistration(
        user,
        "Owned Pool",
        OrganizationRegistrationStatus.PENDING,
        LocalDateTime.parse("2026-12-16T10:00:00"));
    saveRegistration(
        otherUser,
        "Other Pool",
        OrganizationRegistrationStatus.PENDING,
        LocalDateTime.parse("2026-12-16T11:00:00"));

    given()
        .header("Authorization", "Bearer " + token)
        .queryParam("page", 0)
        .queryParam("size", 20)
        .queryParam("sort", "submittedAt,desc")
        .when()
        .get(URL)
        .then()
        .statusCode(200)
        .body("content.size()", equalTo(1))
        .body("content[0].applicantUid", equalTo(USER_UID.toString()))
        .body("content[0].name", equalTo("Owned Pool"))
        .body("totalElements", equalTo(1));
  }

  @Test
  @DisplayName("Should filter applications and return the newest application first")
  void shouldFilterAndSortApplications() {
    user = saveUser(USER_UID);
    saveRegistration(
        user,
        "Old Pool",
        OrganizationRegistrationStatus.PENDING,
        LocalDateTime.parse("2026-12-16T09:00:00"));
    saveRegistration(
        user,
        "Pool Mission",
        OrganizationRegistrationStatus.APPROVED,
        LocalDateTime.parse("2026-12-16T09:00:00"));
    saveRegistration(
        user,
        "Pool House",
        OrganizationRegistrationStatus.APPROVED,
        LocalDateTime.parse("2026-12-16T10:00:00"));

    given()
        .header("Authorization", "Bearer " + token)
        .queryParam("name", "Pool")
        .queryParam("status", "APPROVED")
        .queryParam("sort", "submittedAt,desc")
        .when()
        .get(URL)
        .then()
        .statusCode(200)
        .body("content.size()", equalTo(2))
        .body("content[0].name", equalTo("Pool House"))
        .body("content[0].status", equalTo("APPROVED"));
  }

  @Test
  @DisplayName("Should allow owned detail and deny detail for another applicant")
  void shouldEnforceRegistrationDetailOwnership() {
    user = saveUser(USER_UID);
    User otherUser = saveUser(OTHER_USER_UID);
    OrganizationRegistration owned =
        saveRegistration(
            user,
            "Owned Pool",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T10:00:00"));
    OrganizationRegistration foreign =
        saveRegistration(
            otherUser,
            "Other Pool",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T11:00:00"));

    given()
        .header("Authorization", "Bearer " + token)
        .when()
        .get(URL + "/" + owned.getId())
        .then()
        .statusCode(200)
        .body("applicantUid", equalTo(USER_UID.toString()))
        .body("name", equalTo("Owned Pool"));

    given()
        .header("Authorization", "Bearer " + token)
        .when()
        .get(URL + "/" + foreign.getId())
        .then()
        .statusCode(403);

    given()
        .header("Authorization", "Bearer " + token)
        .when()
        .get(URL + "/404")
        .then()
        .statusCode(404);
  }

  @Test
  @DisplayName("Should allow administrators to list and view applications across applicants")
  void shouldAllowAdministratorToListAndViewApplications() {
    User firstUser = saveUser(USER_UID);
    User secondUser = saveUser(OTHER_USER_UID);
    saveRegistration(
        firstUser,
        "First Pool",
        OrganizationRegistrationStatus.PENDING,
        LocalDateTime.parse("2026-12-16T10:00:00"));
    OrganizationRegistration second =
        saveRegistration(
            secondUser,
            "Second Pool",
            OrganizationRegistrationStatus.APPROVED,
            LocalDateTime.parse("2026-12-16T11:00:00"));
    String adminToken = getToken(ADMIN_USERNAME, ADMIN_PASSWORD);

    given()
        .header("Authorization", "Bearer " + adminToken)
        .when()
        .get(URL)
        .then()
        .statusCode(200)
        .body("content.size()", equalTo(2));

    given()
        .header("Authorization", "Bearer " + adminToken)
        .when()
        .get(URL + "/" + second.getId())
        .then()
        .statusCode(200)
        .body("applicantUid", equalTo(OTHER_USER_UID.toString()))
        .body("name", equalTo("Second Pool"));
  }

  @Test
  @DisplayName("Should approve and reject registrations with terminal persistence")
  void shouldDecideRegistrations() {
    User applicant = saveUser(USER_UID);
    OrganizationRegistration approved =
        saveRegistration(
            applicant,
            "Approved Pool",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T10:00:00"));
    OrganizationRegistration rejected =
        saveRegistration(
            applicant,
            "Rejected Pool",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T11:00:00"));
    String adminToken = getToken(ADMIN_USERNAME, ADMIN_PASSWORD);

    given()
        .header("Authorization", "Bearer " + adminToken)
        .contentType("application/json")
        .body("{\"status\":\"APPROVED\"}")
        .when()
        .patch(URL + "/" + approved.getId())
        .then()
        .statusCode(200)
        .body("status", equalTo("APPROVED"));

    assertThat(organizationRepository.findAll()).hasSize(1);
    assertThat(membershipRepository.findAll()).hasSize(1);
    Long organizationId = organizationRepository.findAll().get(0).getId();
    assertThat(
            membershipRepository.existsByOrganizationIdAndUserUid(
                Objects.requireNonNull(organizationId), USER_UID))
        .isTrue();

    given()
        .header("Authorization", "Bearer " + adminToken)
        .contentType("application/json")
        .body("{\"status\":\"REJECTED\",\"reason\":\"Incomplete documents\"}")
        .when()
        .patch(URL + "/" + rejected.getId())
        .then()
        .statusCode(200)
        .body("status", equalTo("REJECTED"));

    OrganizationRegistration rejectedAfter =
        registrationRepository.findById(Objects.requireNonNull(rejected.getId())).orElseThrow();
    assertThat(rejectedAfter.getDecisionReason()).isEqualTo("Incomplete documents");
    assertThat(organizationRepository.findAll()).hasSize(1);

    given()
        .header("Authorization", "Bearer " + adminToken)
        .contentType("application/json")
        .body("{\"status\":\"APPROVED\"}")
        .when()
        .patch(URL + "/" + approved.getId())
        .then()
        .statusCode(409);
  }

  @Test
  @SneakyThrows
  @DisplayName("Should reject the concurrent approvals for the same registration")
  void shouldEnforceExactlyOnceApproval() {
    User applicant = saveUser(USER_UID);
    OrganizationRegistration approved =
        saveRegistration(
            applicant,
            "Approved Pool",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T10:00:00"));
    String adminToken = getToken(ADMIN_USERNAME, ADMIN_PASSWORD);

    final var responseStatusCount = new ConcurrentHashMap<Integer, Integer>();
    ExecutorService executorService = Executors.newFixedThreadPool(6);
    final var latch = new CountDownLatch(6);

    IntStream.rangeClosed(1, 6)
        .forEach(i ->
            executorService.execute(() -> {
              Response response =
                  given()
                      .header("Authorization", "Bearer " + adminToken)
                      .contentType("application/json")
                      .body("{\"status\":\"APPROVED\"}")
                      .when()
                      .patch(URL + "/" + approved.getId());

              int statusCode = response.getStatusCode();
              responseStatusCount.merge(statusCode, 1, Integer::sum);
              latch.countDown();
            }));

    latch.await();
    executorService.shutdown();

    assertThat(responseStatusCount)
        .hasSizeGreaterThan(1)
        .containsKey(HttpStatus.OK.value())
        .containsKey(HttpStatus.LOCKED.value());

    assertThat(organizationRepository.findAll())
        .as("Concurrent approvals cannot create the same organization multiple times")
        .hasSize(1);
    assertThat(membershipRepository.findAll())
        .as("Concurrent approvals cannot create the same membership multiple times")
        .hasSize(1);

    Long organizationId = organizationRepository.findAll().get(0).getId();
    assertThat(
            membershipRepository.existsByOrganizationIdAndUserUid(
                Objects.requireNonNull(organizationId), USER_UID))
        .isTrue();
  }

  @Test
  @DisplayName("Should reject unauthenticated and non-administrator decisions")
  void shouldAuthorizeDecisions() {
    user = saveUser(USER_UID);
    OrganizationRegistration registration =
        saveRegistration(
            user,
            "Pool House",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T10:00:00"));

    given()
        .contentType("application/json")
        .body("{\"status\":\"APPROVED\"}")
        .when()
        .patch(URL + "/" + registration.getId())
        .then()
        .statusCode(401);

    given()
        .header("Authorization", "Bearer " + token)
        .contentType("application/json")
        .body("{\"status\":\"APPROVED\"}")
        .when()
        .patch(URL + "/" + registration.getId())
        .then()
        .statusCode(403);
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

  private OrganizationRegistration saveRegistration(
      User applicant,
      String name,
      OrganizationRegistrationStatus status,
      LocalDateTime submittedAt) {
    return registrationRepository.saveAndFlush(
        OrganizationRegistration.builder()
            .applicant(applicant)
            .name(name)
            .contactEmail(name.toLowerCase().replace(" ", "-") + "@example.com")
            .phoneNumber("+1 555 12345")
            .serviceStreetAddress("10 Lake Avenue")
            .serviceCity("Minsk")
            .servicePostalCode("220000")
            .serviceCountry("Belarus")
            .status(status)
            .submittedAt(submittedAt)
            .build());
  }

  private void clear() {
    membershipRepository.deleteAll();
    registrationRepository.deleteAll();
    organizationRepository.deleteAll();
    userRepository.deleteAll();
  }
}
