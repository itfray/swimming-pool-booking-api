package pro.itfray.controller;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;
import pro.itfray.api.OrganizationApi;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.OrganizationFilter;
import pro.itfray.dto.OrganizationFilterDto;
import pro.itfray.dto.OrganizationPageDto;
import pro.itfray.dto.OrganizationProfileDto;
import pro.itfray.mapper.organization.OrganizationFilterMapper;
import pro.itfray.mapper.organization.OrganizationPageMapper;
import pro.itfray.mapper.organization.OrganizationProfileMapper;
import pro.itfray.service.organization.OrganizationService;

/** REST controller for organization-related endpoints. */
@Validated
@NullMarked
@RestController
@RequiredArgsConstructor
public class OrganizationController implements OrganizationApi {

  private final OrganizationFilterMapper filterMapper;
  private final OrganizationPageMapper pageMapper;
  private final OrganizationService service;
  private final OrganizationProfileMapper profileMapper;

  /**
   * Retrieves a page of organizations based on the provided filter.
   *
   * @param filterDto optional organization-name filter
   * @return a page of organization profiles
   */
  @Override
  public ResponseEntity<OrganizationPageDto> getOrganizations(
      @Nullable OrganizationFilterDto filterDto, Pageable pageable) {
    OrganizationFilter filter = filterMapper.toEntity(filterDto);

    Page<OrganizationProfileDto> organizations =
        service.getAll(filter, pageable).map(profileMapper::toDto);

    return ResponseEntity.ok(pageMapper.toDto(organizations));
  }

  /**
   * Retrieves an organization profile for an authorized caller.
   *
   * @param id organization identifier
   * @return organization profile
   */
  @Override
  @PreAuthorize("@organizationOwnershipService.isOwner(#id)")
  public ResponseEntity<OrganizationProfileDto> getOrganization(Long id) {
    Optional<Organization> organization = service.get(id);
    return organization
        .map(profileMapper::toDto)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }
}
