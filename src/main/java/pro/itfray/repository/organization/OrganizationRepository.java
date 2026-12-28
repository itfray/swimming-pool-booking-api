package pro.itfray.repository.organization;

import static pro.itfray.util.SpecificationUtils.likeValue;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.Organization_;
import pro.itfray.domain.organization.UserOrganizationMembership;
import pro.itfray.domain.organization.UserOrganizationMembership_;
import pro.itfray.domain.user.User_;

/** Repository for Organization entities. */
@NullMarked
public interface OrganizationRepository
    extends JpaRepository<Organization, Long>, JpaSpecificationExecutor<Organization> {

  /**
   * Matches organizations that have a membership for the given user.
   *
   * @param userUid user's UUID
   * @return a specification matching organizations linked to the user
   */
  static Specification<Organization> hasMemberWithUid(UUID userUid) {
    return (org, query, cb) -> {
      Subquery<Long> membershipQuery = query.subquery(Long.class);
      Root<UserOrganizationMembership> membership =
          membershipQuery.from(UserOrganizationMembership.class);
      membershipQuery
          .select(membership.get(UserOrganizationMembership_.user).get(User_.ID))
          .where(
              cb.equal(membership.get(UserOrganizationMembership_.organization), org),
              cb.equal(membership.get(UserOrganizationMembership_.user).get(User_.UID), userUid));
      return cb.exists(membershipQuery);
    };
  }

  /**
   * Matches organizations whose name contains the given text, ignoring case.
   *
   * @param name name fragment
   * @return a specification matching organization names
   */
  static Specification<Organization> nameContainsIgnoreCase(@Nullable String name) {
    return (org, query, cb) ->
        Objects.nonNull(name)
            ? cb.like(
                cb.lower(org.get(Organization_.NAME)), likeValue(name.toLowerCase(Locale.ROOT)))
            : null;
  }
}
