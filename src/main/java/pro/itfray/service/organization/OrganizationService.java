package pro.itfray.service.organization;

import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import pro.itfray.domain.organization.Organization;
import pro.itfray.domain.organization.OrganizationFilter;

/** Service that provides operations related to organizations. */
@NullMarked
public interface OrganizationService {

  /**
   * Retrieves a page of organizations.
   *
   * @return a page of the organizations
   */
  Page<Organization> getAll(OrganizationFilter filter, Pageable pageable);

  /**
   * Retrieves an organization profile for an authorized caller.
   *
   * @param id organization identifier
   * @return organization profile entity
   */
  Optional<Organization> get(Long id);
}
