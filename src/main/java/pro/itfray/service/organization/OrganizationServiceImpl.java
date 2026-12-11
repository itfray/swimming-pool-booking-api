package pro.itfray.service.organization;

import io.micrometer.observation.annotation.ObservationKeyValue;
import io.micrometer.observation.annotation.Observed;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Order;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.OrganizationFilter;
import pro.itfray.domain.organization.Organization_;
import pro.itfray.repository.organization.OrganizationRepository;

/** Implementation of organization retrieval. */
@Service
@NullMarked
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrganizationServiceImpl implements OrganizationService {

  private final OrganizationRepository organizationRepository;
  private final OrganizationOwnershipService ownershipService;

  @Override
  @Observed(name = "organization.get.all")
  public Page<Organization> getAll(
      @ObservationKeyValue(value = "name", expression = "name ?: 'none'") OrganizationFilter filter,
      @ObservationKeyValue(value = "page", expression = "pageNumber")
      @ObservationKeyValue(value = "size", expression = "pageSize") Pageable pageable) {
    if (pageable.getSort().isUnsorted()) {
      var sort = Sort.by(Order.asc(Organization_.NAME));
      pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    Specification<Organization> specification =
        ownershipService
            .getOwnershipSpecification()
            .and(OrganizationRepository.nameContainsIgnoreCase(filter.getName()));

    return organizationRepository.findAll(specification, pageable);
  }

  @Override
  @Observed(name = "organization.get")
  @PreAuthorize("@organizationOwnershipService.isOwner(#id)")
  public Optional<Organization> get(@ObservationKeyValue("id") Long id) {
    return organizationRepository.findById(id);
  }
}
