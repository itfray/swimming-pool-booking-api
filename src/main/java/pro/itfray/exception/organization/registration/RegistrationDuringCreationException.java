package pro.itfray.exception.organization.registration;

/** Raised when an applicant is creating many concurrent applications in the same time. */
public class RegistrationDuringCreationException extends RuntimeException {

  /** Creates an exception with the cause of the concurrent registration failure. */
  public RegistrationDuringCreationException(Throwable cause) {
    super(cause);
  }
}
