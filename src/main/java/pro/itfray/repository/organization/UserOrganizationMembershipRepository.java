package pro.itfray.repository.organization;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pro.itfray.domain.organization.UserOrganizationMembership;
import pro.itfray.domain.organization.UserOrganizationMembershipId;

/** Repository managing membership relations between users and organizations. */
@NullMarked
public interface UserOrganizationMembershipRepository
    extends JpaRepository<UserOrganizationMembership, UserOrganizationMembershipId> {

  /**
   * Check whether a user belongs to an organization.
   *
   * @param organizationId organization identifier
   * @param userUid user UUID
   * @return whether the membership exists
   */
  boolean existsByOrganizationIdAndUserUid(Long organizationId, UUID userUid);

  /**
   * Find all memberships for the given user's surrogate ID.
   *
   * @param userId user identifier
   * @return memberships belonging to the user
   */
  @Query("select m from UserOrganizationMembership m where m.user.id = :userId")
  List<UserOrganizationMembership> findByUserId(@Param("userId") Long userId);

  /**
   * Find all memberships for the given organization.
   *
   * @param organizationId organization identifier
   * @return memberships belonging to the organization
   */
  @Query("select m from UserOrganizationMembership m where m.organization.id = :organizationId")
  List<UserOrganizationMembership> findByOrganizationId(
      @Param("organizationId") Long organizationId);
}
