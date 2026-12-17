package pro.itfray.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import pro.itfray.domain.user.User;
import pro.itfray.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserOwnershipServiceImplTest {

  private static final UUID UID = UUID.fromString("a4c7e2d6-e7f7-4323-8360-466f1f5c5e26");

  @Mock UserRepository userRepository;

  @InjectMocks UserOwnershipServiceImpl service;

  @AfterEach
  void clearAuthentication() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("Should return the user associated with the authenticated identity")
  void shouldGetCurrentUser() {
    User user = User.builder().uid(UID).build();
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(UID.toString(), null));
    when(userRepository.findByUid(UID)).thenReturn(Optional.of(user));

    assertThat(service.getCurrentUser()).isSameAs(user);
  }

  @Test
  @DisplayName("Should deny access when the authenticated identity has no local user")
  void shouldDenyWhenCurrentUserDoesNotExist() {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(UID.toString(), null));
    when(userRepository.findByUid(UID)).thenReturn(Optional.empty());

    assertThatThrownBy(service::getCurrentUser).isInstanceOf(AccessDeniedException.class);
  }
}
