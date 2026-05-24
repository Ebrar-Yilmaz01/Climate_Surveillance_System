package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.LoginResponseDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link LoginResponseDTO}.
 */
class LoginResponseDTOTest {

    @Test
    void accessorsEqualityHashAndToString() {
        LoginResponseDTO dto = new LoginResponseDTO("jwt-token");
        LoginResponseDTO same = new LoginResponseDTO("jwt-token");
        LoginResponseDTO different = new LoginResponseDTO("other-token");

        assertEquals("jwt-token", dto.token());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("LoginResponseDTO"));
        assertTrue(dto.toString().contains("token=jwt-token"));
    }
}

