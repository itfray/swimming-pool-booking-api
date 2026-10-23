package pro.itfray.service.organization;

import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import pro.itfray.domain.organization.Organization;
import pro.itfray.repository.organization.OrganizationRepository;
import pro.itfray.repository.organization.UserOrganizationMembershipRepository;

/** Resolves the current caller's organization access scope. */
@Service
@NullMarked
@RequiredArgsConstructor
public class OrganizationOwnershipService {

  private static final String ROLE_ADMIN = "ROLE_ADMIN";

  private final UserOrganizationMembershipRepository membershipRepository;

  /**
   * Creates the organization visibility scope for the authenticated caller.
   *
   * @return an unrestricted specification for admins or a membership specification otherwise
   */
  public Specification<Organization> getOwnershipSpecification() {
    Authentication authentication = currentAuthentication();
    if (isAdmin(authentication)) {
      return (organization, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    }
    return OrganizationRepository.hasMemberWithUid(getUserUid(authentication));
  }

  /**
   * Checks access to one organization for use from method security.
   *
   * @param organizationId organization identifier
   * @return whether the authenticated caller is an admin or organization member
   */
  public boolean isOwner(Long organizationId) {
    Authentication authentication = currentAuthentication();
    return isAdmin(authentication)
        || membershipRepository.existsByOrganizationIdAndUserUid(
            organizationId, getUserUid(authentication));
  }

  private Authentication currentAuthentication() {
    return Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication());
  }

  private boolean isAdmin(Authentication authentication) {
    return authentication.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .anyMatch(ROLE_ADMIN::equals);
  }

  private UUID getUserUid(Authentication authentication) {
    return UUID.fromString(authentication.getName());
  }
}
