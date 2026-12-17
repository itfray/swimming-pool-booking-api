package pro.itfray.controller.organization;

import static io.restassured.RestAssured.given;
import static java.util.Objects.requireNonNull;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pro.itfray.AbstractE2eTest;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.UserOrganizationMembership;
import pro.itfray.domain.user.User;
import pro.itfray.repository.UserRepository;
import pro.itfray.repository.organization.OrganizationRepository;
import pro.itfray.repository.organization.UserOrganizationMembershipRepository;

class OrganizationControllerE2eTest extends AbstractE2eTest {

  static final String URL = "/v1/organizations";

  static final String USERNAME = "test";
  static final String ADMIN_USERNAME = "admin";

  static final String PASSWORD = "test";
  static final String ADMIN_PASSWORD = "test";

  static final UUID USER_UID = UUID.fromString("a4c7e2d6-e7f7-4323-8360-466f1f5c5e26");
  static final UUID OTHER_USER_UID = UUID.fromString("3a7e327c-b2b4-4894-9cd3-16426b25e970");

  String token;

  @Autowired UserRepository userRepository;

  @Autowired OrganizationRepository organizationRepository;

  @Autowired UserOrganizationMembershipRepository membershipRepository;

  User user;

  @BeforeEach
  void setUpToken() {
    token = getToken(USERNAME, PASSWORD);
  }

  @AfterEach
  void tearDown() {
    clearUsersAndOrganizations();
  }

  @Test
  @DisplayName("Should return only the current user's organizations and profile fields")
  void shouldReturnOnlyOrganizationsLinkedToCurrentUser() {
    user = saveUser(USER_UID);
    Organization linkedOrganization = saveOrganization("Pool House");
    saveMembership(user, linkedOrganization);

    User anotherUser = saveUser(OTHER_USER_UID);
    Organization anotherOrganization = saveOrganization("Other Pool");
    saveMembership(anotherUser, anotherOrganization);

    given()
        .header("Authorization", "Bearer " + token)
        .when()
        .get(URL)
        .then()
        .statusCode(200)
        .body("content.size()", equalTo(1))
        .body("content[0].id", equalTo(requireNonNull(linkedOrganization.getId()).intValue()))
        .body("content[0].name", equalTo("Pool House"))
        .body("content[0].contactEmail", equalTo("pool-house@example.com"))
        .body("content[0].phoneNumber", equalTo("+1 555 12345"))
        .body("content[0].serviceStreetAddress", equalTo("10 Lake Avenue"))
        .body("content[0].serviceCity", equalTo("Minsk"))
        .body("content[0].servicePostalCode", equalTo("220000"))
        .body("content[0].serviceCountry", equalTo("Belarus"))
        .body("content[0].memberships", nullValue());
  }

  @Test
  @DisplayName("Should return the profile fields of an organization linked to the current user")
  void shouldReturnProfileOfOrganizationLinkedToCurrentUser() {
    user = saveUser(USER_UID);
    Organization organization = saveOrganization("Pool House");
    saveMembership(user, organization);

    given()
        .header("Authorization", "Bearer " + token)
        .when()
        .get(URL + "/" + organization.getId())
        .then()
        .statusCode(200)
        .body("id", equalTo(requireNonNull(organization.getId()).intValue()))
        .body("name", equalTo("Pool House"))
        .body("contactEmail", equalTo("pool-house@example.com"))
        .body("phoneNumber", equalTo("+1 555 12345"))
        .body("serviceStreetAddress", equalTo("10 Lake Avenue"))
        .body("serviceCity", equalTo("Minsk"))
        .body("servicePostalCode", equalTo("220000"))
        .body("serviceCountry", equalTo("Belarus"));
  }

  @Test
  @DisplayName("Should allow an administrator to view any organization's profile")
  void shouldReturnAnyOrganizationProfileForAdministrator() {
    Organization organization = saveOrganization("Pool House");

    given()
        .header("Authorization", "Bearer " + getToken(ADMIN_USERNAME, ADMIN_PASSWORD))
        .when()
        .get(URL + "/" + organization.getId())
        .then()
        .statusCode(200)
        .body("id", equalTo(requireNonNull(organization.getId()).intValue()))
        .body("name", equalTo("Pool House"))
        .body("contactEmail", equalTo("pool-house@example.com"))
        .body("phoneNumber", equalTo("+1 555 12345"))
        .body("serviceStreetAddress", equalTo("10 Lake Avenue"))
        .body("serviceCity", equalTo("Minsk"))
        .body("servicePostalCode", equalTo("220000"))
        .body("serviceCountry", equalTo("Belarus"));
  }

  @Test
  @DisplayName("Should return ok and allow an administrator to see all organizations")
  void shouldReturnOkAndAllOrganizationsForAdministrator() {
    saveOrganization("Pool House");
    saveOrganization("Other Pool");

    given()
        .header("Authorization", "Bearer " + getToken(ADMIN_USERNAME, ADMIN_PASSWORD))
        .queryParam("name", "Pool")
        .queryParam("page", 0)
        .queryParam("size", 2)
        .queryParam("sort", "name,desc")
        .when()
        .get(URL)
        .then()
        .statusCode(200)
        .body("content.size()", equalTo(2))
        .body("content[0].name", equalTo("Pool House"))
        .body("content[1].name", equalTo("Other Pool"))
        .body("number", equalTo(0))
        .body("size", equalTo(2))
        .body("totalElements", equalTo(2))
        .body("totalPages", equalTo(1));
  }

  @Test
  @DisplayName("Should sort organizations by name when sort is unspecified")
  void shouldSortOrganizationsByNameByDefault() {
    saveOrganization("Zulu Pool");
    saveOrganization("Alpha Pool");

    given()
        .header("Authorization", "Bearer " + getToken(ADMIN_USERNAME, ADMIN_PASSWORD))
        .queryParam("page", 0)
        .queryParam("size", 2)
        .when()
        .get(URL)
        .then()
        .statusCode(200)
        .body("content.size()", equalTo(2))
        .body("content[0].name", equalTo("Alpha Pool"))
        .body("content[1].name", equalTo("Zulu Pool"));
  }

  @Test
  @DisplayName("Should filter organizations by name, sort, and paginate the result")
  void shouldFilterSortAndPaginateOrganizations() {
    user = saveUser(USER_UID);
    saveMembership(user, saveOrganization("Alpha Place"));
    saveMembership(user, saveOrganization("Pool North"));
    saveMembership(user, saveOrganization("South Pool"));

    given()
        .header("Authorization", "Bearer " + token)
        .queryParam("name", "Pool")
        .queryParam("page", 0)
        .queryParam("size", 1)
        .queryParam("sort", "name,desc")
        .when()
        .get(URL)
        .then()
        .statusCode(200)
        .body("content.size()", equalTo(1))
        .body("content[0].name", equalTo("South Pool"))
        .body("number", equalTo(0))
        .body("size", equalTo(1))
        .body("totalElements", equalTo(2))
        .body("totalPages", equalTo(2));
  }

  private User saveUser(UUID uid) {
    return userRepository.saveAndFlush(User.builder().uid(uid).build());
  }

  private Organization saveOrganization(String name) {
    return organizationRepository.saveAndFlush(
        Organization.builder()
            .name(name)
            .contactEmail("pool-house@example.com")
            .phoneNumber("+1 555 12345")
            .serviceStreetAddress("10 Lake Avenue")
            .serviceCity("Minsk")
            .servicePostalCode("220000")
            .serviceCountry("Belarus")
            .build());
  }

  private void saveMembership(User member, Organization organization) {
    membershipRepository.saveAndFlush(new UserOrganizationMembership(member, organization));
  }

  private void clearUsersAndOrganizations() {
    membershipRepository.deleteAll();
    organizationRepository.deleteAll();
    userRepository.deleteAll();
  }
}
