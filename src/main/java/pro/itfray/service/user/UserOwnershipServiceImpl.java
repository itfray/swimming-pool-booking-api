package pro.itfray.service.user;

import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import pro.itfray.domain.user.User;
import pro.itfray.repository.UserRepository;

/** Checks whether authenticated identities have local user accounts. */
@Service("userOwnershipService")
@NullMarked
@RequiredArgsConstructor
public class UserOwnershipServiceImpl implements UserOwnershipService {

  private final UserRepository userRepository;

  @Override
  public User getCurrentUser() {
    Authentication authentication = currentAuthentication();
    UUID uid = UUID.fromString(authentication.getName());
    return userRepository
        .findByUid(uid)
        .orElseThrow(() -> new AccessDeniedException("Authenticated user has no local account"));
  }

  private Authentication currentAuthentication() {
    return Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication());
  }
}
