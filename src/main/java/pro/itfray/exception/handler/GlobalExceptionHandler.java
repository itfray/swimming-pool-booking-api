package pro.itfray.exception.handler;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pro.itfray.dto.ErrorDto;
import pro.itfray.dto.ValidationFieldErrorDto;
import pro.itfray.exception.organization.registration.InvalidRegistrationDecisionException;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.exception.organization.registration.TerminalRegistrationDecisionException;

/** Formats known API exceptions as structured JSON responses. */
@Slf4j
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

  /** Handles concurrent change attempts for the same resource. */
  @ExceptionHandler(CannotAcquireLockException.class)
  public ResponseEntity<Object> handleCannotAcquireLock(
      @SuppressWarnings("unused") CannotAcquireLockException exception) {
    log.debug("Concurrent change attempts were made to modify the same resource", exception);
    return ResponseEntity.status(HttpStatus.LOCKED).build();
  }

  /** Handles invalid organization registration decisions. */
  @ExceptionHandler(InvalidRegistrationDecisionException.class)
  public ResponseEntity<ErrorDto> handleInvalidRegistrationDecision(
      @SuppressWarnings("unused") InvalidRegistrationDecisionException exception,
      HttpServletRequest request) {
    return errorResponse(
        HttpStatus.BAD_REQUEST,
        "A rejected registration requires a non-blank reason",
        request,
        null);
  }

  /** Handles attempts to repeat a terminal organization registration decision. */
  @ExceptionHandler(TerminalRegistrationDecisionException.class)
  public ResponseEntity<ErrorDto> handleTerminalRegistrationDecision(
      @SuppressWarnings("unused") TerminalRegistrationDecisionException exception,
      HttpServletRequest request) {
    return errorResponse(
        HttpStatus.CONFLICT,
        "The organization registration application already has a terminal decision",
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
