package at.qe.skeleton.tests.exceptions;

import at.qe.skeleton.exceptions.DuplicateDeviceIdException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link DuplicateDeviceIdException}.
 */
class DuplicateDeviceIdExceptionTest {

    @Test
    void messageIsPreserved() {
        DuplicateDeviceIdException ex = new DuplicateDeviceIdException("duplicate device");

        assertEquals("duplicate device", ex.getMessage());
        assertTrue(ex instanceof RuntimeException);
    }
}

