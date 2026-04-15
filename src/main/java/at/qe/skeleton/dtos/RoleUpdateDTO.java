package at.qe.skeleton.dtos;

import at.qe.skeleton.model.UserxRole;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

/**
 * Data transfer object for replacing role assignments of a user.
 */
public record RoleUpdateDTO(
    @NotNull
    @ArraySchema(schema = @Schema(implementation = UserxRole.class))
    Set<UserxRole> roles
) {
}

