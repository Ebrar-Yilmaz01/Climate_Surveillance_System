package at.qe.skeleton.dtos;

import java.time.OffsetDateTime;

/**
 * Data transfer object representing a consistent API error response payload.
 *
 * @param timestamp timestamp when the error response was created (UTC)
 * @param status HTTP status code
 * @param error HTTP status reason phrase
 * @param message error detail message
 * @param path request path that triggered the error
 */
public record ErrorResponseDTO(
    OffsetDateTime timestamp,
    int status,
    String error,
    String message,
    String path
) {
}

