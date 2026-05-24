package at.qe.skeleton.tests.mappers;

import at.qe.skeleton.dtos.UserxDTO;
import at.qe.skeleton.mappers.UserxMapper;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.model.UserxRole;
import at.qe.skeleton.services.UserxService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link UserxMapper}.
 * Tests cover null handling and both DTO-to-entity and entity-to-DTO mapping branches.
 */
@ExtendWith(MockitoExtension.class)
class UserxMapperTest {

    @Mock
    private UserxService userxService;

    @InjectMocks
    private UserxMapper mapper;

    @Test
    void mapToReturnsNullForNullUser() {
        assertNull(mapper.mapTo(null));
    }

    @Test
    void mapToMapsCompleteUser() {
        Userx creator = new Userx();
        creator.setId(100L);
        Userx updater = new Userx();
        updater.setId(200L);

        Userx user = new Userx();
        user.setId(1L);
        user.setCreateUser(creator);
        user.setCreateDate(LocalDateTime.of(2026, 5, 24, 10, 0));
        user.setUpdateUser(updater);
        user.setUpdateDate(LocalDateTime.of(2026, 5, 24, 11, 0));
        user.setUsername("bob");
        user.setFirstName("Bob");
        user.setLastName("Builder");
        user.setEmail("bob@example.com");
        user.setPhone("123");
        user.setDepartmentId(9L);
        user.setRoomId(3L);
        user.setEnabled(true);
        user.setRoles(Set.of(UserxRole.EMPLOYEE));

        UserxDTO dto = mapper.mapTo(user);

        assertNotNull(dto);
        assertEquals(1L, dto.id());
        assertEquals(100L, dto.createdBy());
        assertEquals(200L, dto.updatedBy());
        assertEquals("bob", dto.username());
        assertEquals("Bob", dto.firstName());
        assertEquals("Builder", dto.lastName());
        assertEquals("bob@example.com", dto.email());
        assertEquals("123", dto.phone());
        assertEquals(9L, dto.departmentId());
        assertEquals(3L, dto.roomId());
        assertEquals(true, dto.enabled());
        assertEquals(Set.of(UserxRole.EMPLOYEE), dto.roles());
    }

    @Test
    void mapFromReturnsNullForNullDto() {
        assertNull(mapper.mapFrom(null));
    }

    @Test
    void mapFromLoadsExistingUserWhenIdExists() {
        Userx existing = new Userx();
        existing.setId(11L);
        when(userxService.loadUser(11L)).thenReturn(Optional.of(existing));

        UserxDTO dto = new UserxDTO(
            11L,
            null,
            null,
            null,
            null,
            "user",
            "A",
            "B",
            "a@b",
            "42",
            4L,
            8L,
            true,
            Set.of(UserxRole.MANAGEMENT)
        );

        Userx mapped = mapper.mapFrom(dto);

        assertEquals(existing, mapped);
        assertEquals("A", mapped.getFirstName());
        assertEquals("B", mapped.getLastName());
        assertEquals("a@b", mapped.getEmail());
        assertEquals("42", mapped.getPhone());
        assertEquals(true, mapped.isEnabled());
        assertEquals(Set.of(UserxRole.MANAGEMENT), mapped.getRoles());
        verify(userxService).loadUser(11L);
    }

    @Test
    void mapFromCreatesNewUserWhenDtoIdIsNullOrMissing() {
        UserxDTO withoutId = new UserxDTO(
            null,
            null,
            null,
            null,
            null,
            "u",
            "First",
            "Last",
            "f@l",
            "1",
            null,
            null,
            false,
            Set.of(UserxRole.EMPLOYEE)
        );

        Userx fromNullId = mapper.mapFrom(withoutId);
        assertNull(fromNullId.getId());
        assertEquals("First", fromNullId.getFirstName());

        UserxDTO withUnknownId = new UserxDTO(
            77L,
            null,
            null,
            null,
            null,
            "u2",
            "First2",
            "Last2",
            "f2@l2",
            "2",
            null,
            null,
            true,
            Set.of(UserxRole.SYSTEM_ADMIN)
        );
        when(userxService.loadUser(77L)).thenReturn(Optional.empty());

        Userx fromMissingId = mapper.mapFrom(withUnknownId);
        assertNull(fromMissingId.getId());
        assertEquals("First2", fromMissingId.getFirstName());
        assertEquals(true, fromMissingId.isEnabled());
    }
}

