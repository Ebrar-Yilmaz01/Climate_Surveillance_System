package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.DepartmentDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link DepartmentDTO}.
 */
class DepartmentDTOTest {

    @Test
    void accessorsEqualityHashAndToString() {
        DepartmentDTO dto = new DepartmentDTO(1L, "Engineering", 10L, true);
        DepartmentDTO same = new DepartmentDTO(1L, "Engineering", 10L, true);
        DepartmentDTO different = new DepartmentDTO(2L, "Engineering", 10L, true);

        assertEquals(1L, dto.id());
        assertEquals("Engineering", dto.name());
        assertEquals(10L, dto.buildingId());
        assertEquals(true, dto.enabled());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("DepartmentDTO"));
        assertTrue(dto.toString().contains("name=Engineering"));
    }
}

