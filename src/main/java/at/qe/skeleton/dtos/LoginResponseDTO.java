package at.qe.skeleton.dtos;

/**
 * Response payload returned after successful authentication.
 *
 * @param token JWT bearer token that must be sent in the Authorization header.
 */
public record LoginResponseDTO(String token) {
}
