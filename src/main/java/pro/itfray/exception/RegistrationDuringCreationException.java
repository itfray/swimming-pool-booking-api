package pro.itfray.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Raised when an applicant is creating many concurrent applications in the same time. */
@ResponseStatus(
    value = HttpStatus.LOCKED,
    reason = "The applicant is creating many concurrent applications in the same time")
public class RegistrationDuringCreationException extends RuntimeException {

  /** Creates an exception with the cause of the concurrent registration failure. */
  public RegistrationDuringCreationException(Throwable cause) {
    super(cause);
  }
}
