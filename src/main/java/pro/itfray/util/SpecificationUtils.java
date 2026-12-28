package pro.itfray.util;

import lombok.experimental.UtilityClass;
import org.jspecify.annotations.NullMarked;

/** Utilities for building JPA specification values. */
@NullMarked
@UtilityClass
public class SpecificationUtils {

  /**
   * Converts a value into an escaped pattern for a SQL LIKE expression.
   *
   * @param value value to convert
   * @return escaped LIKE pattern
   */
  public static String likeValue(String value) {
    StringBuilder sb = new StringBuilder(value.length() + 10);
    sb.append('%');
    value.chars().forEach(ch -> escapeCharacter(sb, (char) ch));
    sb.append('%');
    return sb.toString();
  }

  private static void escapeCharacter(StringBuilder sb, char ch) {
    switch (ch) {
      case '%', '_', '\\':
        sb.append('\\');
        break;
      default:
        break;
    }
    sb.append(ch);
  }
}
