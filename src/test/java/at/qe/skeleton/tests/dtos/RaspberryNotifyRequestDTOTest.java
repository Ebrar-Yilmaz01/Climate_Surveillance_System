package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.RaspberryNotifyRequestDTO;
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
 * Unit tests for {@link RaspberryNotifyRequestDTO}.
 */
class RaspberryNotifyRequestDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void accessorsEqualityHashAndToString() {
        RaspberryNotifyRequestDTO dto = new RaspberryNotifyRequestDTO("http://raspberry");
        RaspberryNotifyRequestDTO same = new RaspberryNotifyRequestDTO("http://raspberry");
        RaspberryNotifyRequestDTO different = new RaspberryNotifyRequestDTO("http://other");

        assertEquals("http://raspberry", dto.baseUrl());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("RaspberryNotifyRequestDTO"));
        assertTrue(dto.toString().contains("baseUrl=http://raspberry"));
    }

    @Test
    void validationRejectsBlankBaseUrl() {
        RaspberryNotifyRequestDTO dto = new RaspberryNotifyRequestDTO(" ");
        Set<ConstraintViolation<RaspberryNotifyRequestDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }
}

