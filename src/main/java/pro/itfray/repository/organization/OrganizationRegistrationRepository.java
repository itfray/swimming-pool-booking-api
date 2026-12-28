package pro.itfray.repository.organization;

import static pro.itfray.util.SpecificationUtils.likeValue;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.organization.registration.OrganizationRegistration_;
import pro.itfray.domain.user.User;
import pro.itfray.domain.user.User_;

/** Repository for organization reg applications. */
@NullMarked
public interface OrganizationRegistrationRepository
    extends JpaRepository<OrganizationRegistration, Long>,
        JpaSpecificationExecutor<OrganizationRegistration> {

  /** Finds an application with its applicant profile initialized. */
  @Override
  @EntityGraph(attributePaths = OrganizationRegistration_.APPLICANT)
  Optional<OrganizationRegistration> findById(Long id);

  /** Finds a page with applicant profiles initialized for DTO mapping. */
  @Override
  @EntityGraph(attributePaths = OrganizationRegistration_.APPLICANT)
  Page<OrganizationRegistration> findAll(
      Specification<OrganizationRegistration> specification, Pageable pageable);

  /** Counts applications with a status for a single applicant. */
  long countByApplicantAndStatus(User applicant, OrganizationRegistrationStatus status);

  /** Matches applications submitted by the given applicant UID. */
  static Specification<OrganizationRegistration> applicantUidEquals(UUID applicantUid) {
    return (reg, query, cb) ->
        cb.equal(reg.get(OrganizationRegistration_.applicant).get(User_.UID), applicantUid);
  }

  /** Matches applications with the given status. */
  static Specification<OrganizationRegistration> statusEquals(
      @Nullable OrganizationRegistrationStatus status) {
    return (reg, query, cb) ->
        status == null ? null : cb.equal(reg.get(OrganizationRegistration_.STATUS), status);
  }

  /** Matches names containing the given case-insensitive text. */
  static Specification<OrganizationRegistration> nameContainsIgnoreCase(@Nullable String name) {
    return containsIgnoreCase(OrganizationRegistration_.NAME, name);
  }

  /** Matches contact emails containing the given case-insensitive text. */
  static Specification<OrganizationRegistration> contactEmailContainsIgnoreCase(
      @Nullable String contactEmail) {
    return containsIgnoreCase(OrganizationRegistration_.CONTACT_EMAIL, contactEmail);
  }

  /** Matches phone numbers containing the given case-insensitive text. */
  static Specification<OrganizationRegistration> phoneNumberContainsIgnoreCase(
      @Nullable String phoneNumber) {
    return containsIgnoreCase(OrganizationRegistration_.PHONE_NUMBER, phoneNumber);
  }

  /** Matches service street addresses containing the given case-insensitive text. */
  static Specification<OrganizationRegistration> serviceStreetAddressContainsIgnoreCase(
      @Nullable String serviceStreetAddress) {
    return containsIgnoreCase(
        OrganizationRegistration_.SERVICE_STREET_ADDRESS, serviceStreetAddress);
  }

  /** Matches service cities containing the given case-insensitive text. */
  static Specification<OrganizationRegistration> serviceCityContainsIgnoreCase(
      @Nullable String serviceCity) {
    return containsIgnoreCase(OrganizationRegistration_.SERVICE_CITY, serviceCity);
  }

  /** Matches service postal codes containing the given case-insensitive text. */
  static Specification<OrganizationRegistration> servicePostalCodeContainsIgnoreCase(
      @Nullable String servicePostalCode) {
    return containsIgnoreCase(OrganizationRegistration_.SERVICE_POSTAL_CODE, servicePostalCode);
  }

  /** Matches service countries containing the given case-insensitive text. */
  static Specification<OrganizationRegistration> serviceCountryContainsIgnoreCase(
      @Nullable String serviceCountry) {
    return containsIgnoreCase(OrganizationRegistration_.SERVICE_COUNTRY, serviceCountry);
  }

  private static Specification<OrganizationRegistration> containsIgnoreCase(
      String attribute, @Nullable String value) {
    return (reg, query, cb) ->
        Objects.nonNull(value)
            ? cb.like(cb.lower(reg.get(attribute)), likeValue(value.toLowerCase(Locale.ROOT)))
            : null;
  }
}
