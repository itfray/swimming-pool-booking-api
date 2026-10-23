package pro.itfray.repository.organization;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.UserOrganizationMembership;
import pro.itfray.domain.user.User;
import pro.itfray.repository.AbstractDataJpaIntegrationTest;
import pro.itfray.repository.UserRepository;

class OrganizationRepositoryIntegrationTest extends AbstractDataJpaIntegrationTest {

  private static final UUID USER_UID = UUID.fromString("837d87ac-0960-4a84-b4a6-c46e8ab66bd4");

  @Autowired private OrganizationRepository repository;

  @Autowired private UserRepository userRepository;

  @Autowired private UserOrganizationMembershipRepository membershipRepository;

  @BeforeEach
  void tearDown() {
    repository.deleteAll();
  }

  @Test
  @DisplayName("Should save and find an organization")
  void shouldSaveAndFindOrganization() {
    var organization =
        Organization.builder()
            .name("Pool House")
            .contactEmail("mgr@poolhouse.dev")
            .phoneNumber("+1 555 12345")
            .serviceStreetAddress("10 Lake Avenue")
            .serviceCity("Minsk")
            .servicePostalCode("220000")
            .serviceCountry("Belarus")
            .build();
    repository.save(organization);

    assertThat(organization.getId()).as("Organization ID should not be null").isNotNull();

    Optional<Organization> foundOrg = repository.findById(organization.getId());
    assertThat(foundOrg).isEqualTo(Optional.of(organization));
  }

  @Test
  @DisplayName("Should apply membership and name specifications")
  void shouldApplyMembershipAndNameSpecifications() {
    User user = userRepository.save(User.builder().uid(USER_UID).build());
    Organization visibleOrganization = repository.save(organization("Pool House"));
    repository.save(organization("Pool Resort"));
    Organization nonMatchingOrganization = repository.save(organization("Lake House"));
    membershipRepository.save(new UserOrganizationMembership(user, visibleOrganization));
    membershipRepository.save(new UserOrganizationMembership(user, nonMatchingOrganization));

    var organizations =
        repository.findAll(
            OrganizationRepository.hasMemberWithUid(USER_UID)
                .and(OrganizationRepository.nameContainsIgnoreCase("pool")),
            Pageable.unpaged());

    assertThat(organizations).containsExactly(visibleOrganization);
  }

  private static Organization organization(String name) {
    return Organization.builder()
        .name(name)
        .contactEmail("mgr@poolhouse.dev")
        .phoneNumber("+1 555 12345")
        .serviceStreetAddress("10 Lake Avenue")
        .serviceCity("Minsk")
        .servicePostalCode("220000")
        .serviceCountry("Belarus")
        .build();
  }
}
