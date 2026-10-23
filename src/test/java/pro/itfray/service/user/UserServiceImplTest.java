package pro.itfray.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import pro.itfray.domain.user.Theme;
import pro.itfray.domain.user.User;
import pro.itfray.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

  static final UUID ID1 = UUID.randomUUID();
  static final UUID ID2 = UUID.randomUUID();
  static final UUID ID3 = UUID.randomUUID();

  @Mock UserRepository repository;

  @InjectMocks
  UserServiceImpl service;

  @Test
  @DisplayName("Should create a new user when it does not exist in the repository")
  void shouldCreateUserWhenMissing() {
    when(repository.findByUid(ID1)).thenReturn(Optional.empty());
    when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    User user = service.create(ID1);

    assertThat(user.getUid()).isEqualTo(ID1);
    assertThat(user.getTheme()).isEqualTo(Theme.WHITE);
  }

  @Test
  @DisplayName("Should return an existing user when it exists in the repository")
  void shouldReturnExistingUser() {
    User existing = User.builder().uid(ID2).theme(Theme.BLACK).build();
    when(repository.findByUid(ID2)).thenReturn(Optional.of(existing));

    User user = service.create(ID2);

    assertThat(user).isSameAs(existing);
  }

  @Test
  @DisplayName("Should handle DataIntegrityViolationException by returning user from repository")
  void shouldHandleDataIntegrityViolationException() {
    User createdUser = User.builder().uid(ID3).theme(Theme.WHITE).build();
    when(repository.findByUid(ID3))
        .thenReturn(Optional.empty())
        .thenReturn(Optional.of(createdUser));
    when(repository.save(any()))
        .thenThrow(new DataIntegrityViolationException("Duplicate key value"));

    User user = service.create(ID3);

    assertThat(user).isSameAs(createdUser);
  }

  @Test
  @DisplayName(
      "Should throw exception when DataIntegrityViolationException occurs and user not found")
  void shouldThrowExceptionWhenUserNotFoundAfterIntegrityViolation() {
    when(repository.findByUid(ID1)).thenReturn(Optional.empty());
    when(repository.save(any()))
        .thenThrow(new DataIntegrityViolationException("Duplicate key value"));

    assertThatThrownBy(() -> service.create(ID1))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("Should find an existing user by id")
  void shouldFindExistingUserById() {
    User existing = User.builder().uid(ID2).theme(Theme.BLACK).build();
    when(repository.findByUid(ID2)).thenReturn(Optional.of(existing));

    Optional<User> user = service.get(ID2);

    assertThat(user).contains(existing);
  }

  @Test
  @DisplayName("Should return empty optional when user not found")
  void shouldReturnEmptyWhenUserNotFound() {
    when(repository.findByUid(ID1)).thenReturn(Optional.empty());

    Optional<User> user = service.get(ID1);

    assertThat(user).isEmpty();
  }
}
