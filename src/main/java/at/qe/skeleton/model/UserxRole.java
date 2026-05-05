package at.qe.skeleton.model;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.security.core.GrantedAuthority;

/**
 * Enumeration of available user roles.
 *
 * This class is part of the skeleton project provided for students of the
 * course "Software Engineering" offered by the University of Innsbruck.
*/
@Schema(description = "Enumeration of available user roles.", enumAsRef = true)
public enum UserxRole implements GrantedAuthority {
    EMPLOYEE,
    DEPARTMENT_HEAD,
    MANAGEMENT,
    BUILDING_ADMIN,
    SYSTEM_ADMIN;

    /**
     * Returns the authority name used by Spring Security.
     *
     * @return the role name as authority string.
     */
    @Override
    public String getAuthority() {
        return name();
    }
}
