package pro.itfray.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SpecificationUtilsTest {

  @Test
  @DisplayName("Should wrap an ordinary value in LIKE wildcards")
  void shouldWrapOrdinaryValue() {
    assertThat(SpecificationUtils.likeValue("swimming")).isEqualTo("%swimming%");
  }

  @Test
  @DisplayName("Should return double wildcards for an empty value")
  void shouldWrapEmptyValue() {
    assertThat(SpecificationUtils.likeValue("")).isEqualTo("%%");
  }

  @Test
  @DisplayName("Should escape percent and underscore characters")
  void shouldEscapeWildcardCharacters() {
    assertThat(SpecificationUtils.likeValue("50%_off"))
        .isEqualTo("%50\\%\\_off%");
  }

  @Test
  @DisplayName("Should escape backslash characters")
  void shouldEscapeBackslash() {
    assertThat(SpecificationUtils.likeValue("pool\\lane"))
        .isEqualTo("%pool\\\\lane%");
  }
}
