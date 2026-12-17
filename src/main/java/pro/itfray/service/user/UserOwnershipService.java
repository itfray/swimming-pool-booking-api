package pro.itfray.service.user;

import org.jspecify.annotations.NullMarked;
import pro.itfray.domain.user.User;

/** Provides checks for ownership of local user accounts. */
@NullMarked
public interface UserOwnershipService {

  /**
   * Retrieves the local user associated with the authenticated identity.
   *
   * @return the current local user
   * @throws org.springframework.security.access.AccessDeniedException if no local user exists
   */
  User getCurrentUser();
}
