package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.RaspberryHintDTO;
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
 * Unit tests for {@link RaspberryHintDTO}.
 */
class RaspberryHintDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void accessorsEqualityHashAndToString() {
        RaspberryHintDTO dto = new RaspberryHintDTO("S1", "R1", "CODE", "Text", "INFO", null);
        RaspberryHintDTO same = new RaspberryHintDTO("S1", "R1", "CODE", "Text", "INFO", null);
        RaspberryHintDTO different = new RaspberryHintDTO("S1", "R1", "CODE2", "Text", "INFO", null);

        assertEquals("S1", dto.sensorId());
        assertEquals("R1", dto.roomId());
        assertEquals("CODE", dto.code());
        assertEquals("Text", dto.text());
        assertEquals("INFO", dto.severity());
        assertEquals(null, dto.expiresAt());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("RaspberryHintDTO"));
        assertTrue(dto.toString().contains("code=CODE"));
    }

    @Test
    void validationRejectsBlankCodeAndText() {
        RaspberryHintDTO dto = new RaspberryHintDTO(null, null, " ", " ", null, null);
        Set<ConstraintViolation<RaspberryHintDTO>> violations = validator.validate(dto);

        assertEquals(2, violations.size());
        assertFalse(violations.isEmpty());
    }
}

