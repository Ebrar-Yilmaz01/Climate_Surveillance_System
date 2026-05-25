package at.qe.skeleton.tests.service;

import at.qe.skeleton.dtos.RoomOccupancyDTO;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.repositories.AbsenceRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.UserxRepository;
import at.qe.skeleton.services.OccupancyService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Unit tests for {@link OccupancyService}.
 */
@ExtendWith(MockitoExtension.class)
class OccupancyServiceUnitTest {

    private UserxRepository userxRepository;
    private AbsenceRepository absenceRepository;
    private RoomRepository roomRepository;
    private OccupancyService occupancyService;

    @BeforeEach
    void setUp() {
        userxRepository = Mockito.mock(UserxRepository.class);
        absenceRepository = Mockito.mock(AbsenceRepository.class);
        roomRepository = Mockito.mock(RoomRepository.class);
        occupancyService = new OccupancyService(userxRepository, absenceRepository, roomRepository);
    }

    @Test
    void calculateCurrentOccupancyUsesRepositories() {
        Mockito.when(userxRepository.countByRoomId(1L)).thenReturn(10L);
        Mockito.when(absenceRepository.countDistinctAbsentUsersInRoomAt(Mockito.eq(1L), Mockito.any(LocalDateTime.class)))
            .thenReturn(3L);

        int occupancy = occupancyService.calculateCurrentOccupancy(1L);

        Assertions.assertEquals(7, occupancy);
    }

    @Test
    void calculateCurrentOccupancyNeverBelowZero() {
        LocalDateTime timestamp = LocalDateTime.now();
        Mockito.when(userxRepository.countByRoomId(2L)).thenReturn(2L);
        Mockito.when(absenceRepository.countDistinctAbsentUsersInRoomAt(2L, timestamp)).thenReturn(5L);

        int occupancy = occupancyService.calculateCurrentOccupancy(2L, timestamp);

        Assertions.assertEquals(0, occupancy);
    }

    @Test
    void isPrivacyActiveReturnsTrueWhenRoomMissing() {
        Mockito.when(roomRepository.findById(3L)).thenReturn(Optional.empty());

        Assertions.assertTrue(occupancyService.isPrivacyActive(3L));
    }

    @Test
    void isPrivacyActiveReturnsFalseForCommonRoom() {
        Room room = new Room();
        room.setId(4L);
        room.setRoomType(RoomType.COMMON);
        room.setMinOccupancy(10);

        Mockito.when(roomRepository.findById(4L)).thenReturn(Optional.of(room));

        Assertions.assertFalse(occupancyService.isPrivacyActive(4L));
    }

    @Test
    void isPrivacyActiveUsesDefaultMinOccupancyForOffice() {
        LocalDateTime timestamp = LocalDateTime.now();
        Room room = new Room();
        room.setId(5L);
        room.setRoomType(RoomType.OFFICE);
        room.setMinOccupancy(0);

        Mockito.when(roomRepository.findById(5L)).thenReturn(Optional.of(room));
        Mockito.when(userxRepository.countByRoomId(5L)).thenReturn(1L);
        Mockito.when(absenceRepository.countDistinctAbsentUsersInRoomAt(5L, timestamp)).thenReturn(0L);

        Assertions.assertTrue(occupancyService.isPrivacyActive(5L, timestamp));
    }

    @Test
    void getCurrentOccupancyForAllRoomsBuildsDtos() {
        Room office = new Room();
        office.setId(6L);
        office.setRoomType(RoomType.OFFICE);
        office.setMinOccupancy(0);

        Room common = new Room();
        common.setId(7L);
        common.setRoomType(RoomType.COMMON);
        common.setMinOccupancy(10);

        Mockito.when(roomRepository.findAll()).thenReturn(List.of(office, common));
        Mockito.when(userxRepository.countByRoomId(6L)).thenReturn(1L);
        Mockito.when(absenceRepository.countDistinctAbsentUsersInRoomAt(Mockito.eq(6L), Mockito.any(LocalDateTime.class)))
            .thenReturn(0L);
        Mockito.when(userxRepository.countByRoomId(7L)).thenReturn(2L);
        Mockito.when(absenceRepository.countDistinctAbsentUsersInRoomAt(Mockito.eq(7L), Mockito.any(LocalDateTime.class)))
            .thenReturn(1L);

        List<RoomOccupancyDTO> result = occupancyService.getCurrentOccupancyForAllRooms();

        Assertions.assertEquals(2, result.size());
        RoomOccupancyDTO officeDto = result.get(0);
        RoomOccupancyDTO commonDto = result.get(1);

        Assertions.assertEquals(6L, officeDto.roomId());
        Assertions.assertEquals(0, officeDto.minOccupancyRequired());
        Assertions.assertEquals(1, officeDto.currentOccupancy());
        Assertions.assertTrue(officeDto.privacyActive());

        Assertions.assertEquals(7L, commonDto.roomId());
        Assertions.assertEquals(10, commonDto.minOccupancyRequired());
        Assertions.assertEquals(1, commonDto.currentOccupancy());
        Assertions.assertFalse(commonDto.privacyActive());
    }
}

