package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.BuildingUpdateDTO;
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
 * Unit tests for {@link BuildingUpdateDTO}.
 */
class BuildingUpdateDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void accessorsEqualityHashAndToString() {
        BuildingUpdateDTO dto = new BuildingUpdateDTO("HQ", "Main Street 1");
        BuildingUpdateDTO same = new BuildingUpdateDTO("HQ", "Main Street 1");
        BuildingUpdateDTO different = new BuildingUpdateDTO("Branch", "Main Street 1");

        assertEquals("HQ", dto.name());
        assertEquals("Main Street 1", dto.address());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("BuildingUpdateDTO"));
        assertTrue(dto.toString().contains("name=HQ"));
    }

    @Test
    void validationRejectsBlankName() {
        BuildingUpdateDTO dto = new BuildingUpdateDTO(" ", "Any");
        Set<ConstraintViolation<BuildingUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }
}

