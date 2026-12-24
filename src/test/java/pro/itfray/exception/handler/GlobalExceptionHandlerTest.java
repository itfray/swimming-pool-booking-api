package pro.itfray.exception.handler;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import pro.itfray.dto.ErrorDto;
import pro.itfray.exception.organization.registration.PendingRegistrationLimitExceededException;
import pro.itfray.exception.organization.registration.RegistrationDuringCreationException;

class GlobalExceptionHandlerTest {

  private static final String REQUEST_PATH = "/v1/organizations/registrations";

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
  private final MockHttpServletRequest request = new MockHttpServletRequest();

  @BeforeEach
  void setUp() {
    request.setRequestURI(REQUEST_PATH);
  }

  @Test
  void shouldReturnConflictForPendingRegistrationLimit() {
    ErrorDto response =
        handler
            .handlePendingRegistrationLimitExceeded(
                new PendingRegistrationLimitExceededException(), request)
            .getBody();

    assertThat(response).isNotNull();
    assertThat(response.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
    assertThat(response.getError())
        .isEqualTo("The applicant has reached the pending organization registration limit");
    assertThat(response.getPath()).isEqualTo(REQUEST_PATH);
    assertThat(response.getTimestamp().getNano() % 1_000_000).isZero();
    assertThat(response.getFields()).isNull();
  }

  @Test
  void shouldReturnLockedForConcurrentRegistration() {
    ErrorDto response =
        handler
            .handleRegistrationDuringCreation(
                new RegistrationDuringCreationException(new IllegalStateException()), request)
            .getBody();

    assertThat(response).isNotNull();
    assertThat(response.getStatus()).isEqualTo(HttpStatus.LOCKED.value());
    assertThat(response.getError())
        .isEqualTo("The applicant is creating many concurrent applications in the same time");
    assertThat(response.getPath()).isEqualTo(REQUEST_PATH);
    assertThat(response.getTimestamp().getNano() % 1_000_000).isZero();
    assertThat(response.getFields()).isNull();
  }

  @Test
  void shouldGroupAllValidationErrorsByField() {
    BeanPropertyBindingResult bindingResult =
        new BeanPropertyBindingResult(new Object(), "registration");
    bindingResult.addError(
        new FieldError("registration", "serviceCity", "", false, null, null, "must match pattern"));
    bindingResult.addError(
        new FieldError("registration", "serviceCity", "", false, null, null, "size is invalid"));
    // noinspection DataFlowIssue
    MethodArgumentNotValidException exception =
        new MethodArgumentNotValidException(null, bindingResult);

    ErrorDto response = handler.handleValidationFailure(exception, request).getBody();

    assertThat(response).isNotNull();
    assertThat(response.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
    assertThat(response.getError()).isEqualTo("Validation failed");
    assertThat(response.getPath()).isEqualTo(REQUEST_PATH);
    assertThat(response.getTimestamp().getNano() % 1_000_000).isZero();
    assertThat(response.getFields()).hasSize(1);
    assertThat(response.getFields().get(0).getName()).isEqualTo("serviceCity");
    assertThat(response.getFields().get(0).getErrors())
        .containsExactlyInAnyOrder("must match pattern", "size is invalid");
  }
}
