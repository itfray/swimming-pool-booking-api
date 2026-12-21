package pro.itfray.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Raised when an applicant has reached their pending registration limit. */
@ResponseStatus(
    value = HttpStatus.CONFLICT,
    reason = "The applicant has reached the pending organization registration limit")
public class PendingRegistrationLimitExceededException extends RuntimeException {}
