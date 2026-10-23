package pro.itfray.service.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import pro.itfray.repository.organization.UserOrganizationMembershipRepository;

@ExtendWith(MockitoExtension.class)
class OrganizationOwnershipServiceTest {

  private static final UUID USER_UID = UUID.fromString("837d87ac-0960-4a84-b4a6-c46e8ab66bd4");
  private static final long ORGANIZATION_ID = 1L;

  @Mock UserOrganizationMembershipRepository membershipRepository;

  @InjectMocks OrganizationOwnershipService ownershipService;

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("Should create a visibility specification for a representative")
  void shouldCreateRepresentativeVisibilitySpecification() {
    authenticate(USER_UID, false);

    assertThat(ownershipService.getOwnershipSpecification()).isNotNull();
  }

  @Test
  @DisplayName("Should create a visibility specification for an administrator")
  void shouldCreateAdministratorVisibilitySpecification() {
    authenticate(USER_UID, true);

    assertThat(ownershipService.getOwnershipSpecification()).isNotNull();
    verifyNoInteractions(membershipRepository);
  }

  @Test
  @DisplayName("Should allow an organization member")
  void shouldAllowOrganizationMember() {
    authenticate(USER_UID, false);
    when(membershipRepository.existsByOrganizationIdAndUserUid(ORGANIZATION_ID, USER_UID))
        .thenReturn(true);

    assertThat(ownershipService.isOwner(ORGANIZATION_ID)).isTrue();
  }

  @Test
  @DisplayName("Should deny a user who is not an organization member")
  void shouldDenyNonMember() {
    authenticate(USER_UID, false);
    when(membershipRepository.existsByOrganizationIdAndUserUid(ORGANIZATION_ID, USER_UID))
        .thenReturn(false);

    assertThat(ownershipService.isOwner(ORGANIZATION_ID)).isFalse();
  }

  @Test
  @DisplayName("Should allow an administrator to access an existing organization")
  void shouldAllowAdministrator() {
    authenticate(USER_UID, true);

    assertThat(ownershipService.isOwner(ORGANIZATION_ID)).isTrue();
    verifyNoInteractions(membershipRepository);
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
