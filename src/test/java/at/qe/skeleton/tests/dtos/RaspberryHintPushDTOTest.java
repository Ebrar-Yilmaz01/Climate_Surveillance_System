package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.RaspberryHintDTO;
import at.qe.skeleton.dtos.RaspberryHintPushDTO;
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
 * Unit tests for {@link RaspberryHintPushDTO}.
 */
class RaspberryHintPushDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void accessorsEqualityHashAndToString() {
        RaspberryHintDTO hint = new RaspberryHintDTO("S1", "R1", "CODE", "Text", "INFO", null);
        RaspberryHintPushDTO dto = new RaspberryHintPushDTO("http://raspberry", hint);
        RaspberryHintPushDTO same = new RaspberryHintPushDTO("http://raspberry", hint);
        RaspberryHintPushDTO different = new RaspberryHintPushDTO("http://other", hint);

        assertEquals("http://raspberry", dto.baseUrl());
        assertEquals(hint, dto.hint());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("RaspberryHintPushDTO"));
        assertTrue(dto.toString().contains("baseUrl=http://raspberry"));
    }

    @Test
    void validationRejectsBlankBaseUrl() {
        RaspberryHintDTO hint = new RaspberryHintDTO("S1", "R1", "CODE", "Text", "INFO", null);
        RaspberryHintPushDTO dto = new RaspberryHintPushDTO(" ", hint);
        Set<ConstraintViolation<RaspberryHintPushDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }

    @Test
    void validationRejectsNullOrInvalidHint() {
        RaspberryHintPushDTO missingHint = new RaspberryHintPushDTO("http://raspberry", null);
        Set<ConstraintViolation<RaspberryHintPushDTO>> missingHintViolations = validator.validate(missingHint);

        RaspberryHintDTO invalidHint = new RaspberryHintDTO(null, null, " ", " ", null, null);
        RaspberryHintPushDTO invalidHintDto = new RaspberryHintPushDTO("http://raspberry", invalidHint);
        Set<ConstraintViolation<RaspberryHintPushDTO>> invalidHintViolations = validator.validate(invalidHintDto);

        assertFalse(missingHintViolations.isEmpty());
        assertFalse(invalidHintViolations.isEmpty());
    }
}

