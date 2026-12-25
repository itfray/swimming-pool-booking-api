package pro.itfray.service.ownership;

import java.util.Objects;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Base service providing authentication and ownership checks.
 */
public abstract class AbstractOwnershipService {

  protected static final String ROLE_ADMIN = "ROLE_ADMIN";

  /**
   * Returns the authentication associated with the current security context.
   *
   * @return the current authentication
   */
  protected Authentication currentAuthentication() {
    return Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication());
  }

  /**
   * Checks whether the authenticated principal has the administrator role.
   *
   * @param authentication authentication to inspect
   * @return {@code true} if the principal is an administrator
   */
  protected boolean isAdmin(Authentication authentication) {
    return authentication.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .anyMatch(ROLE_ADMIN::equals);
  }

  /**
   * Extracts the user UUID from the authenticated principal name.
   *
   * @param authentication authentication containing the principal name
   * @return user UUID
   */
  protected UUID getUserUid(Authentication authentication) {
    return UUID.fromString(authentication.getName());
  }
}
