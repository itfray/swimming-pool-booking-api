package pro.itfray.exception.handler;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pro.itfray.dto.ErrorDto;
import pro.itfray.dto.ValidationFieldErrorDto;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.exception.organization.registration.RegistrationDuringCreationException;

/** Formats known API exceptions as structured JSON responses. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final String VALIDATION_FAILED = "Validation failed";

  /** Handles requests rejected by bean validation. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorDto> handleValidationFailure(
      MethodArgumentNotValidException exception, HttpServletRequest request) {
    Map<String, List<String>> errorsByField = new TreeMap<>();
    exception
        .getBindingResult()
        .getFieldErrors()
        .forEach(fieldError ->
            errorsByField
                .computeIfAbsent(fieldError.getField(), field -> new ArrayList<>())
                .add(
                    Objects.requireNonNull(
                        fieldError.getDefaultMessage(), "Validation error message is required")));

    List<ValidationFieldErrorDto> fields =
        errorsByField.entrySet().stream()
            .map(entry -> new ValidationFieldErrorDto(entry.getKey(), entry.getValue()))
            .toList();

    return errorResponse(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, fields);
  }

  /** Handles applicants who have reached the pending registration limit. */
  @ExceptionHandler(PendingRegistrationLimitExceededException.class)
  public ResponseEntity<ErrorDto> handlePendingRegistrationLimitExceeded(
      @SuppressWarnings("unused") PendingRegistrationLimitExceededException exception,
      HttpServletRequest request) {
    return errorResponse(
        HttpStatus.CONFLICT,
        "The applicant has reached the pending organization registration limit",
        request,
        null);
  }

  /** Handles concurrent registration attempts by the same applicant. */
  @ExceptionHandler(RegistrationDuringCreationException.class)
  public ResponseEntity<ErrorDto> handleRegistrationDuringCreation(
      @SuppressWarnings("unused") RegistrationDuringCreationException exception,
      HttpServletRequest request) {
    return errorResponse(
        HttpStatus.LOCKED,
        "The applicant is creating many concurrent applications in the same time",
        request,
        null);
  }

  private ResponseEntity<ErrorDto> errorResponse(
      HttpStatus status,
      String error,
      HttpServletRequest request,
      List<ValidationFieldErrorDto> fields) {
    ErrorDto response = new ErrorDto();
    response.setTimestamp(Instant.now().truncatedTo(ChronoUnit.MILLIS));
    response.setStatus(status.value());
    response.setError(error);
    response.setPath(request.getRequestURI());
    response.setFields(fields);
    return ResponseEntity.status(status).body(response);
  }
}
