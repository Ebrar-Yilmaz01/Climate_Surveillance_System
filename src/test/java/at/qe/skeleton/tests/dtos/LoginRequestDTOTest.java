package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.LoginRequestDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link LoginRequestDTO}.
 */
class LoginRequestDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void accessorsEqualityHashAndToString() {
        LoginRequestDTO dto = new LoginRequestDTO("alice", "secret");
        LoginRequestDTO same = new LoginRequestDTO("alice", "secret");
        LoginRequestDTO different = new LoginRequestDTO("bob", "secret");

        assertEquals("alice", dto.username());
        assertEquals("secret", dto.password());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("LoginRequestDTO"));
        assertTrue(dto.toString().contains("username=alice"));
    }

    @Test
    void validationRejectsBlankUsernameAndPassword() {
        LoginRequestDTO dto = new LoginRequestDTO(" ", " ");
        Set<ConstraintViolation<LoginRequestDTO>> violations = validator.validate(dto);

        assertEquals(2, violations.size());
        assertFalse(violations.isEmpty());
    }
}

