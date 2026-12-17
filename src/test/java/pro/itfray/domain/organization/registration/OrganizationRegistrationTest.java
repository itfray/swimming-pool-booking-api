package pro.itfray.domain.organization.registration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OrganizationRegistrationTest {

  @Test
  @DisplayName("Should return true when comparing same object instance")
  void shouldReturnTrueWhenSameInstance() {
    OrganizationRegistration registration = registration(1L);

    // noinspection EqualsWithItself
    assertThat(registration).isEqualTo(registration);
  }

  @Test
  @DisplayName("Should return true when comparing registrations with same id")
  void shouldReturnTrueWhenIdsAreEqual() {
    OrganizationRegistration registration1 = registration(1L);
    OrganizationRegistration registration2 = registration(1L);

    assertThat(registration1).isEqualTo(registration2);
  }

  @Test
  @DisplayName("Should return false when comparing registrations with different ids")
  void shouldReturnFalseWhenIdsAreDifferent() {
    OrganizationRegistration registration1 = registration(1L);
    OrganizationRegistration registration2 = registration(2L);

    assertThat(registration1).isNotEqualTo(registration2);
  }

  @Test
  @DisplayName("Should return false when comparing registration with null")
  void shouldReturnFalseWhenComparedWithNull() {
    OrganizationRegistration registration = registration(1L);

    assertThat(registration).isNotEqualTo(null);
  }

  @Test
  @DisplayName("Should return false when comparing with different class")
  void shouldReturnFalseWhenComparedWithDifferentClass() {
    OrganizationRegistration registration = registration(1L);

    // noinspection AssertBetweenInconvertibleTypes
    assertThat(registration).isNotEqualTo("not a registration");
  }

  @Test
  @DisplayName("Should return false when registration id is null")
  void shouldReturnFalseWhenRegistrationIdIsNull() {
    OrganizationRegistration registration1 = registration(null);
    OrganizationRegistration registration2 = registration(2L);

    assertThat(registration1).isNotEqualTo(registration2);
  }

  @Test
  @DisplayName("Should return false when two registrations have null ids")
  void shouldReturnFalseWhenBothRegistrationIdsAreNull() {
    OrganizationRegistration registration1 = registration(null);
    OrganizationRegistration registration2 = registration(null);

    assertThat(registration1).isNotEqualTo(registration2);
  }

  @Test
  @DisplayName("Should return same hashCode for registrations of same class")
  void shouldReturnSameHashCodeForSameClass() {
    OrganizationRegistration registration1 = registration(1L);
    OrganizationRegistration registration2 = registration(2L);

    assertThat(registration1).hasSameHashCodeAs(registration2);
  }

  private OrganizationRegistration registration(Long id) {
    return OrganizationRegistration.builder().id(id).build();
  }
}
