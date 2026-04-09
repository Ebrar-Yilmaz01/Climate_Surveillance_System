package at.qe.skeleton.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Data transfer object for fully updating an existing user.
 *
 * The username is immutable and therefore not part of this DTO.
 * Password is optional. When provided, it's re-hashed before persistence.
 */
public record UserxUpdateDTO(
    @Size(min = 1, message = "Password must not be blank")
    String password,
    String firstName,
    String lastName,
    @Email
    String email,
    String phone,
    Boolean enabled,
    Long departmentId
) {
}

