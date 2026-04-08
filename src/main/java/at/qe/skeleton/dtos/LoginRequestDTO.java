package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload used for user login.
 *
 * @param username is an unique username of the user trying to authenticate.
 * @param password is a clear text password submitted for authentication.
 */
public record LoginRequestDTO(
	@NotBlank(message = "Username is required") String username,
	@NotBlank(message = "Password is required") String password
) {
}
