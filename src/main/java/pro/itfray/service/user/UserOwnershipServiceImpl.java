package pro.itfray.service.user;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import pro.itfray.domain.user.User;
import pro.itfray.repository.UserRepository;
import pro.itfray.service.ownership.AbstractOwnershipService;

/** Checks whether authenticated identities have local user accounts. */
@Service
@NullMarked
@RequiredArgsConstructor
public class UserOwnershipServiceImpl extends AbstractOwnershipService
    implements UserOwnershipService {

  private final UserRepository userRepository;

  @Override
  public User getCurrentUser() {
    Authentication authentication = currentAuthentication();
    UUID uid = UUID.fromString(authentication.getName());
    return userRepository
        .findByUid(uid)
        .orElseThrow(() -> new AccessDeniedException("Authenticated user has no local account"));
  }
}
