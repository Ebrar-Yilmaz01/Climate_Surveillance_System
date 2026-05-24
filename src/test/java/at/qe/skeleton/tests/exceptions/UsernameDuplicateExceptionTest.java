package at.qe.skeleton.tests.exceptions;

import at.qe.skeleton.exceptions.UsernameDuplicateException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link UsernameDuplicateException}.
 */
class UsernameDuplicateExceptionTest {

    @Test
    void messageIsPreserved() {
        UsernameDuplicateException ex = new UsernameDuplicateException("duplicate username");

        assertEquals("duplicate username", ex.getMessage());
        assertTrue(ex instanceof RuntimeException);
    }

    @Test
    void responseStatusAnnotationIsConflict() {
        ResponseStatus annotation = UsernameDuplicateException.class.getAnnotation(ResponseStatus.class);

        assertNotNull(annotation);
        assertEquals(HttpStatus.CONFLICT, annotation.value());
    }
}

