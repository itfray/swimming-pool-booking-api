package pro.itfray.repository.organization;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import pro.itfray.domain.organization.registration.OrganizationRegistration;
import pro.itfray.domain.organization.registration.OrganizationRegistrationStatus;
import pro.itfray.domain.user.User;
import pro.itfray.repository.AbstractDataJpaIntegrationTest;
import pro.itfray.repository.UserRepository;

class OrganizationRegistrationRepositoryIntegrationTest
    extends AbstractDataJpaIntegrationTest {

  @Autowired private OrganizationRegistrationRepository repository;

  @Autowired private UserRepository userRepository;

  @BeforeEach
  void tearDown() {
    repository.deleteAll();
  }

  @Test
  @DisplayName("Should scope applications and apply status and profile specifications")
  void shouldScopeAndApplyCombinedSpecifications() {
    UUID firstUid = UUID.randomUUID();
    UUID secondUid = UUID.randomUUID();
    User first = userRepository.save(User.builder().uid(firstUid).build());
    User second = userRepository.save(User.builder().uid(secondUid).build());
    OrganizationRegistration matching =
        repository.save(
            registration(
                first,
                "Pool House",
                "pool-house@example.com",
                "+1 555",
                "Lake Avenue",
                "Minsk",
                "220000",
                "Belarus",
                OrganizationRegistrationStatus.PENDING,
                LocalDateTime.parse("2026-12-16T10:00:00")));
    repository.save(
        registration(
            second,
            "Pool House",
            "pool-house@example.com",
            "+1 555",
            "Lake Avenue",
            "Minsk",
            "220000",
            "Belarus",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T11:00:00")));

    Page<OrganizationRegistration> registrations =
        repository.findAll(
            OrganizationRegistrationRepository.applicantUidEquals(firstUid)
                .and(
                    OrganizationRegistrationRepository.statusEquals(
                        OrganizationRegistrationStatus.PENDING))
                .and(
                    OrganizationRegistrationRepository.nameContainsIgnoreCase("pool"))
                .and(
                    OrganizationRegistrationRepository.contactEmailContainsIgnoreCase(
                        "HOUSE@"))
                .and(
                    OrganizationRegistrationRepository.phoneNumberContainsIgnoreCase(
                        "555"))
                .and(
                    OrganizationRegistrationRepository.serviceStreetAddressContainsIgnoreCase(
                        "lake"))
                .and(
                    OrganizationRegistrationRepository.serviceCityContainsIgnoreCase(
                        "minsk"))
                .and(
                    OrganizationRegistrationRepository.servicePostalCodeContainsIgnoreCase(
                        "220"))
                .and(
                    OrganizationRegistrationRepository.serviceCountryContainsIgnoreCase(
                        "belarus")),
            PageRequest.of(0, 20, Sort.by("submittedAt").descending()));

    assertThat(registrations.getContent()).containsExactly(matching);
  }

  @Test
  @DisplayName("Should return no applications for null filter values")
  void shouldHandleNullFilterValues() {
    User applicant =
        userRepository.save(User.builder().uid(UUID.randomUUID()).build());
    repository.save(
        registration(
            applicant,
            "Pool House",
            "pool-house@example.com",
            "+1 555",
            "Lake Avenue",
            "Minsk",
            "220000",
            "Belarus",
            OrganizationRegistrationStatus.PENDING,
            LocalDateTime.parse("2026-12-16T10:00:00")));

    assertThat(
            repository.findAll(
                OrganizationRegistrationRepository.statusEquals(null)
                    .and(
                        OrganizationRegistrationRepository.nameContainsIgnoreCase(null))
                    .and(
                        OrganizationRegistrationRepository.contactEmailContainsIgnoreCase(
                            null)),
                PageRequest.of(0, 20)))
        .hasSize(1);
  }

  private static OrganizationRegistration registration(
      User applicant,
      String name,
      String contactEmail,
      String phoneNumber,
      String streetAddress,
      String city,
      String postalCode,
      String country,
      OrganizationRegistrationStatus status,
      LocalDateTime submittedAt) {
    return OrganizationRegistration.builder()
        .applicant(applicant)
        .name(name)
        .contactEmail(contactEmail)
        .phoneNumber(phoneNumber)
        .serviceStreetAddress(streetAddress)
        .serviceCity(city)
        .servicePostalCode(postalCode)
        .serviceCountry(country)
        .status(status)
        .submittedAt(submittedAt)
        .build();
  }
}
