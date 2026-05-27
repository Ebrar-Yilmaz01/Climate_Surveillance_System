package at.qe.skeleton.tests.exceptions;

import at.qe.skeleton.dtos.ErrorResponseDTO;
import at.qe.skeleton.exceptions.DuplicateDeviceIdException;
import at.qe.skeleton.exceptions.EntityNotFoundException;
import at.qe.skeleton.exceptions.GlobalExceptionHandler;
import at.qe.skeleton.exceptions.PrivacyViolationException;
import at.qe.skeleton.exceptions.UsernameDuplicateException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;

/**
 * Unit tests for {@link GlobalExceptionHandler}.
 */
class GlobalExceptionHandlerTest {

    private static final String PATH = "/api/test";

    @Test
    void handleMethodArgumentNotValidFormatsErrors() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "payload");
        bindingResult.addError(new FieldError("payload", "name", "must not be blank"));
        bindingResult.addError(new ObjectError("payload", "payload invalid"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter(), bindingResult);

        ResponseEntity<ErrorResponseDTO> response = handler.handleMethodArgumentNotValid(ex, request);

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertTrue(response.getBody().message().contains("name must not be blank"));
        Assertions.assertTrue(response.getBody().message().contains("payload invalid"));
    }

    @Test
    void handleMethodArgumentNotValidHandlesEmptyErrors() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "payload");
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter(), bindingResult);

        ResponseEntity<ErrorResponseDTO> response = handler.handleMethodArgumentNotValid(ex, request);

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("Validation failed", response.getBody().message());
    }

    @Test
    void handleAccessDeniedUsesDefaultMessage() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseEntity<ErrorResponseDTO> response = handler.handleAccessDeniedException(new AccessDeniedException(null), request);

        Assertions.assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("Access is denied", response.getBody().message());
    }

    @Test
    void handleEntityNotFoundUsesReasonPhraseWhenMessageMissing() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseEntity<ErrorResponseDTO> response = handler.handleEntityNotFoundException(new EntityNotFoundException(null), request);

        Assertions.assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals(HttpStatus.NOT_FOUND.getReasonPhrase(), response.getBody().message());
    }

    @Test
    void handlePrivacyViolationReturnsUnprocessableEntity() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseEntity<ErrorResponseDTO> response = handler.handlePrivacyViolationException(new PrivacyViolationException("privacy"), request);

        Assertions.assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("privacy", response.getBody().message());
    }

    @Test
    void handleDuplicateDeviceIdReturnsConflict() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseEntity<ErrorResponseDTO> response = handler.handleDuplicateDeviceIdException(new DuplicateDeviceIdException("dup"), request);

        Assertions.assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("dup", response.getBody().message());
    }

    @Test
    void handleUsernameDuplicateReturnsConflict() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseEntity<ErrorResponseDTO> response = handler.handleUsernameDuplicateException(new UsernameDuplicateException("user"), request);

        Assertions.assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("user", response.getBody().message());
    }

    @Test
    void handleResponseStatusExceptionUsesReasonPhraseWhenMissingReason() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseStatusException ex = new ResponseStatusException(HttpStatus.NOT_FOUND);
        ResponseEntity<ErrorResponseDTO> response = handler.handleResponseStatusException(ex, request);

        Assertions.assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals(HttpStatus.NOT_FOUND.getReasonPhrase(), response.getBody().message());
    }

    @Test
    void handleResponseStatusExceptionUsesCustomReason() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseStatusException ex = new ResponseStatusException(HttpStatus.BAD_REQUEST, "bad request");
        ResponseEntity<ErrorResponseDTO> response = handler.handleResponseStatusException(ex, request);

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("bad request", response.getBody().message());
    }

    @Test
    void handleDataAccessExceptionReturnsInternalServerError() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseEntity<ErrorResponseDTO> response = handler.handleDataAccessException(
            new DataAccessResourceFailureException("db"),
            request
        );

        Assertions.assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("Database error occurred", response.getBody().message());
    }

    @Test
    void handleGenericExceptionReturnsInternalServerError() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRequestURI()).thenReturn(PATH);

        ResponseEntity<ErrorResponseDTO> response = handler.handleGenericException(new RuntimeException("boom"), request);

        Assertions.assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("Unexpected error occurred", response.getBody().message());
    }

    private MethodParameter methodParameter() throws NoSuchMethodException {
        Method method = DummyController.class.getDeclaredMethod("submit", DummyPayload.class);
        return new MethodParameter(method, 0);
    }

    private static class DummyController {
        @SuppressWarnings("unused")
        void submit(@Valid DummyPayload payload) {
            // Intentionally empty: only used to obtain a MethodParameter for validation tests.
        }
    }

    private record DummyPayload(String value) {
    }
}

