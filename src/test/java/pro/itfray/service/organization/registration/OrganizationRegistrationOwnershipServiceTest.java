package pro.itfray.service.organization.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.user.User;

class OrganizationRegistrationOwnershipServiceTest {

  private static final UUID USER_UID = UUID.fromString("837d87ac-0960-4a84-b4a6-c46e8ab66bd4");
  private static final UUID OTHER_USER_UID =
      UUID.fromString("a02e3a05-36a2-4f78-a8df-a61b8ec0ee4e");

  private final OrganizationRegistrationOwnershipService ownershipService =
      new OrganizationRegistrationOwnershipService();

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("Should create an applicant scope for a representative")
  void shouldCreateApplicantVisibilitySpecification() {
    authenticate(USER_UID, false);

    Specification<OrganizationRegistration> scope = ownershipService.getApplicantScope();

    assertThat(scope).isNotNull();
  }

  @Test
  @DisplayName("Should create an unrestricted scope for an administrator")
  void shouldCreateAdministratorVisibilitySpecification() {
    authenticate(USER_UID, true);
    CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
    CriteriaQuery<?> criteriaQuery = mock(CriteriaQuery.class);
    // noinspection unchecked
    Root<OrganizationRegistration> root = mock(Root.class);
    Predicate unrestrictedPredicate = mock(Predicate.class);
    when(criteriaBuilder.conjunction()).thenReturn(unrestrictedPredicate);

    Specification<OrganizationRegistration> scope = ownershipService.getApplicantScope();

    assertThat(scope.toPredicate(root, criteriaQuery, criteriaBuilder))
        .isSameAs(unrestrictedPredicate);
  }

  @Test
  @DisplayName("Should allow access when the registration is absent")
  void shouldAllowAbsentRegistration() {
    authenticate(USER_UID, false);

    assertThat(ownershipService.isOwner(null)).isTrue();
  }

  @Test
  @DisplayName("Should allow an administrator to access a registration")
  void shouldAllowAdministratorToAccessRegistration() {
    authenticate(USER_UID, true);
    OrganizationRegistration registration =
        OrganizationRegistration.builder()
            .applicant(User.builder().uid(OTHER_USER_UID).build())
            .build();

    assertThat(ownershipService.isOwner(registration)).isTrue();
  }

  @Test
  @DisplayName("Should allow the registration applicant")
  void shouldAllowRegistrationApplicant() {
    authenticate(USER_UID, false);
    OrganizationRegistration registration =
        OrganizationRegistration.builder().applicant(User.builder().uid(USER_UID).build()).build();

    assertThat(ownershipService.isOwner(registration)).isTrue();
  }

  @Test
  @DisplayName("Should deny another applicant")
  void shouldDenyDifferentApplicant() {
    authenticate(USER_UID, false);
    OrganizationRegistration registration =
        OrganizationRegistration.builder()
            .applicant(User.builder().uid(OTHER_USER_UID).build())
            .build();

    assertThat(ownershipService.isOwner(registration)).isFalse();
  }

  @Test
  @DisplayName("Should reject a registration with no applicant")
  void shouldRejectRegistrationWithNoApplicant() {
    authenticate(USER_UID, false);
    OrganizationRegistration registration =
        OrganizationRegistration.builder().applicant(null).build();

    assertThatThrownBy(() -> ownershipService.isOwner(registration))
        .isInstanceOf(NullPointerException.class);
  }

  @SuppressWarnings("SameParameterValue")
  private static void authenticate(UUID userUid, boolean admin) {
    var authentication =
        admin
            ? new TestingAuthenticationToken(
                userUid.toString(), "password", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
            : new TestingAuthenticationToken(userUid.toString(), "password");
    SecurityContextHolder.getContext().setAuthentication(authentication);
  }
}
