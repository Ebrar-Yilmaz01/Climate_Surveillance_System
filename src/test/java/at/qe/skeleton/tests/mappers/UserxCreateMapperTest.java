package at.qe.skeleton.tests.mappers;

import at.qe.skeleton.dtos.UserxCreateDTO;
import at.qe.skeleton.mappers.UserxCreateMapper;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.model.UserxRole;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link UserxCreateMapper}.
 * Tests cover one-way mapping and unsupported reverse mapping behavior.
 */
class UserxCreateMapperTest {

    private final UserxCreateMapper mapper = new UserxCreateMapper();

    @Test
    void mapToThrowsUnsupportedOperationException() {
        Userx user = new Userx();
        assertThrows(UnsupportedOperationException.class, () -> mapper.mapTo(user));
    }

    @Test
    void mapFromMapsAllFields() {
        UserxCreateDTO dto = new UserxCreateDTO(
            "alice",
            "secret",
            "Alice",
            "Doe",
            "alice@example.com",
            "+43-1",
            true,
            Set.of(UserxRole.EMPLOYEE, UserxRole.MANAGEMENT)
        );

        Userx user = mapper.mapFrom(dto);

        assertEquals("alice", user.getUsername());
        assertEquals("secret", user.getPassword());
        assertEquals("Alice", user.getFirstName());
        assertEquals("Doe", user.getLastName());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals("+43-1", user.getPhone());
        assertEquals(true, user.isEnabled());
        assertEquals(dto.roles(), user.getRoles());
    }
}
