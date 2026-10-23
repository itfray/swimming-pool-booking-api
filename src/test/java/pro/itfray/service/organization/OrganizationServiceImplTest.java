package pro.itfray.service.organization;

import static java.util.Collections.emptyList;
import static java.util.Objects.nonNull;
import static java.util.Objects.requireNonNull;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.OrganizationFilter;
import pro.itfray.domain.organization.Organization_;
import pro.itfray.repository.organization.OrganizationRepository;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceImplTest {

  @Mock OrganizationRepository organizationRepository;

  @Mock OrganizationOwnershipService ownershipService;

  @InjectMocks OrganizationServiceImpl service;

  @Nested
  @DisplayName("Get organization by id")
  class Get {

    @Test
    @DisplayName("Should find an organization by ID")
    void shouldFindOrganizationById() {
      Organization organization = Organization.builder().id(1L).name("Pool House").build();
      when(organizationRepository.findById(1L)).thenReturn(Optional.of(organization));

      assertThat(service.get(1L)).contains(organization);
    }

    @Test
    @DisplayName("Should return empty optional for a missing organization")
    void shouldReturnEmptyForMissingOrganization() {
      when(organizationRepository.findById(99L)).thenReturn(Optional.empty());

      assertThat(service.get(99L)).isEmpty();
    }
  }

  @Nested
  @DisplayName("Get all organizations")
  class GetAll {

    @Test
    @DisplayName("Should query organizations with the caller visibility scope")
    void shouldQueryOrganizationsWithVisibilitySpecification() {
      Pageable pageable = Pageable.ofSize(10);
      Pageable sortedPageable = PageRequest.of(0, 10, Sort.by(Organization_.NAME));
      Page<Organization> page = new PageImpl<>(emptyList());
      Specification<Organization> visibilitySpecification =
          (organization, query, criteriaBuilder) -> criteriaBuilder.conjunction();
      when(ownershipService.getOwnershipSpecification()).thenReturn(visibilitySpecification);
      when(organizationRepository.findAll(
              org.mockito.ArgumentMatchers.<Specification<Organization>>any(), eq(sortedPageable)))
          .thenReturn(page);

      assertThat(service.getAll(OrganizationFilter.builder().build(), pageable)).isSameAs(page);

      verify(organizationRepository)
          .findAll(
              org.mockito.ArgumentMatchers.<Specification<Organization>>any(), eq(sortedPageable));
    }

    @Test
    @DisplayName("Should preserve an explicitly requested sort")
    void shouldPreserveRequestedSort() {
      Pageable pageable = PageRequest.of(0, 10, Sort.by(Organization_.NAME).descending());
      Page<Organization> page = new PageImpl<>(emptyList(), pageable, 0);
      when(ownershipService.getOwnershipSpecification())
          .thenReturn((organization, query, criteriaBuilder) -> criteriaBuilder.conjunction());
      when(organizationRepository.findAll(
              org.mockito.ArgumentMatchers.<Specification<Organization>>any(), eq(pageable)))
          .thenReturn(page);

      assertThat(service.getAll(OrganizationFilter.builder().build(), pageable)).isSameAs(page);
    }

    @Test
    @DisplayName("Should use a default sort if it is unspecified")
    void shouldUseDefaultSort() {
      Pageable pageable = PageRequest.of(0, 10, Sort.by(Organization_.NAME));
      Page<Organization> page = new PageImpl<>(emptyList(), pageable, 0);
      when(ownershipService.getOwnershipSpecification())
          .thenReturn((organization, query, criteriaBuilder) -> criteriaBuilder.conjunction());
      when(organizationRepository.findAll(
              org.mockito.ArgumentMatchers.<Specification<Organization>>any(),
              argThat((Pageable p) ->
                  nonNull(p.getSort().getOrderFor(Organization_.NAME))
                      && requireNonNull(p.getSort().getOrderFor(Organization_.NAME))
                          .isAscending())))
          .thenReturn(page);

      assertThat(service.getAll(OrganizationFilter.builder().build(), pageable)).isSameAs(page);
    }
  }
}
