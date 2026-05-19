package at.qe.skeleton.exceptions;

import at.qe.skeleton.dtos.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Global exception handler that produces consistent JSON error responses.
 *
 * Logs database errors for operational visibility.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Handles validation failures for request payloads.
     *
     * @param ex validation exception
     * @param request HTTP request information
     * @return error response with status {@code 400}
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodArgumentNotValid(
        MethodArgumentNotValidException ex,
        HttpServletRequest request
    ) {
        String message = formatValidationMessage(ex);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message, request.getRequestURI());
    }

    /**
     * Handles access denied exceptions raised by Spring Security.
     *
     * @param ex access denied exception
     * @param request HTTP request information
     * @return error response with status {@code 403}
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDeniedException(
        AccessDeniedException ex,
        HttpServletRequest request
    ) {
        String message = ex.getMessage() == null ? "Access is denied" : ex.getMessage();
        return buildErrorResponse(HttpStatus.FORBIDDEN, message, request.getRequestURI());
    }

    /**
     * Handles entity not found errors.
     *
     * @param ex not found exception
     * @param request HTTP request information
     * @return error response with status {@code 404}
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleEntityNotFoundException(
        EntityNotFoundException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
    }

    /**
     * Handles privacy violations when data access is restricted.
     *
     * @param ex privacy violation exception
     * @param request HTTP request information
     * @return error response with status {@code 422}
     */
    @ExceptionHandler(PrivacyViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handlePrivacyViolationException(
        PrivacyViolationException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), request.getRequestURI());
    }

    /**
     * Handles duplicate device identifier conflicts.
     *
     * @param ex duplicate device exception
     * @param request HTTP request information
     * @return error response with status {@code 409}
     */
    @ExceptionHandler(DuplicateDeviceIdException.class)
    public ResponseEntity<ErrorResponseDTO> handleDuplicateDeviceIdException(
        DuplicateDeviceIdException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage(), request.getRequestURI());
    }

    /**
     * Handles duplicate username conflicts.
     *
     * @param ex duplicate username exception
     * @param request HTTP request information
     * @return error response with status {@code 409}
     */
    @ExceptionHandler(UsernameDuplicateException.class)
    public ResponseEntity<ErrorResponseDTO> handleUsernameDuplicateException(
        UsernameDuplicateException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage(), request.getRequestURI());
    }

    /**
     * Handles ResponseStatusException to keep error payloads consistent.
     *
     * @param ex response status exception
     * @param request HTTP request information
     * @return error response with the configured status
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponseDTO> handleResponseStatusException(
        ResponseStatusException ex,
        HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String message = ex.getReason() == null ? status.getReasonPhrase() : ex.getReason();
        return buildErrorResponse(status, message, request.getRequestURI());
    }

    /**
     * Handles database access errors.
     *
     * @param ex database access exception
     * @param request HTTP request information
     * @return error response with status {@code 500}
     */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataAccessException(
        DataAccessException ex,
        HttpServletRequest request
    ) {
        log.error("Database error on {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Database error occurred", request.getRequestURI());
    }

    /**
     * Handles unexpected exceptions.
     *
     * @param ex unexpected exception
     * @param request HTTP request information
     * @return error response with status {@code 500}
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGenericException(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error occurred", request.getRequestURI());
    }

    private ResponseEntity<ErrorResponseDTO> buildErrorResponse(HttpStatus status, String message, String path) {
        String resolvedMessage = message == null || message.isBlank() ? status.getReasonPhrase() : message;
        ErrorResponseDTO payload = new ErrorResponseDTO(
            OffsetDateTime.now(ZoneOffset.UTC),
            status.value(),
            status.getReasonPhrase(),
            resolvedMessage,
            path
        );
        return ResponseEntity.status(status).body(payload);
    }

    private String formatValidationMessage(MethodArgumentNotValidException ex) {
        List<String> errors = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
            errors.add(error.getField() + " " + error.getDefaultMessage())
        );
        for (ObjectError error : ex.getBindingResult().getGlobalErrors()) {
            errors.add(error.getObjectName() + " " + error.getDefaultMessage());
        }
        if (errors.isEmpty()) {
            return "Validation failed";
        }
        return "Validation failed: " + errors.stream().collect(Collectors.joining("; "));
    }
}
