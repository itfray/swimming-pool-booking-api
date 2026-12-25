package pro.itfray.service.organization;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import pro.itfray.domain.organization.Organization;
import pro.itfray.repository.organization.OrganizationRepository;
import pro.itfray.repository.organization.UserOrganizationMembershipRepository;
import pro.itfray.service.ownership.AbstractOwnershipService;

/** Resolves the current caller's organization access scope. */
@Service
@NullMarked
@RequiredArgsConstructor
public class OrganizationOwnershipService extends AbstractOwnershipService {

  private final UserOrganizationMembershipRepository membershipRepository;

  /**
   * Creates the organization visibility scope for the authenticated caller.
   *
   * @return an unrestricted specification for admins or a membership specification otherwise
   */
  public Specification<Organization> getOwnerScope() {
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
}
