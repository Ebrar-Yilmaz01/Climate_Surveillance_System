package at.qe.skeleton.tests.service;

import at.qe.skeleton.model.Absence;
import at.qe.skeleton.model.AbsenceType;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.AbsenceRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.UserxRepository;
import at.qe.skeleton.services.ClimateDataPointService;
import at.qe.skeleton.services.OccupancyService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.web.WebAppConfiguration;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Integration tests for occupancy calculation and climate privacy persistence rules.
 */
@SpringBootTest
@WebAppConfiguration
public class OccupancyServiceTest {

    @Autowired
    private OccupancyService occupancyService;

    @Autowired
    private ClimateDataPointService climateDataPointService;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserxRepository userxRepository;

    @Autowired
    private AbsenceRepository absenceRepository;

    @Autowired
    private ClimateDataPointRepository climateDataPointRepository;

    /**
     * Verifies the acceptance criterion: with 3 out of 5 users present privacy mode is active.
     */
    @Test
    @DirtiesContext
    public void testPrivacyIsActiveWhenThreeOfFiveUsersArePresent() {
        LocalDateTime evaluationTime = LocalDateTime.now();
        Room officeRoom = createRoom("Office-A", RoomType.OFFICE, 5);

        Userx user1 = createUser("occ-user-1", officeRoom.getId());
        Userx user2 = createUser("occ-user-2", officeRoom.getId());
        createUser("occ-user-3", officeRoom.getId());
        createUser("occ-user-4", officeRoom.getId());
        createUser("occ-user-5", officeRoom.getId());

        createAbsence(user1.getId(), evaluationTime.minusHours(2), evaluationTime.plusHours(2), AbsenceType.VACATION);
        createAbsence(user2.getId(), evaluationTime.minusHours(1), evaluationTime.plusHours(1), AbsenceType.SICK_LEAVE);

        int currentOccupancy = occupancyService.calculateCurrentOccupancy(officeRoom.getId(), evaluationTime);
        Assertions.assertEquals(3, currentOccupancy, "Expected occupancy to be 3 out of 5 assigned users.");
        Assertions.assertTrue(
                occupancyService.isPrivacyActive(officeRoom.getId(), evaluationTime),
                "Privacy mode should be active when occupancy is below the minimum threshold."
        );
    }

    /**
     * Verifies that office measurements are not stored while privacy mode is active.
     */
    @Test
    @DirtiesContext
    public void testOfficeClimateDataPointIsNotStoredWhenPrivacyIsActive() {
        LocalDateTime now = LocalDateTime.now();
        Room officeRoom = createRoom("Office-B", RoomType.OFFICE, 5);

        Userx user1 = createUser("office-user-1", officeRoom.getId());
        Userx user2 = createUser("office-user-2", officeRoom.getId());
        createUser("office-user-3", officeRoom.getId());
        createUser("office-user-4", officeRoom.getId());
        createUser("office-user-5", officeRoom.getId());

        createAbsence(user1.getId(), now.minusHours(1), now.plusHours(1), AbsenceType.OTHER);
        createAbsence(user2.getId(), now.minusHours(1), now.plusHours(1), AbsenceType.PARENTAL_LEAVE);

        ClimateDataPoint dataPoint = createClimateDataPoint(officeRoom.getId());
        Optional<ClimateDataPoint> storedDataPoint = climateDataPointService.storeClimateDataPoint(dataPoint);

        Assertions.assertTrue(storedDataPoint.isEmpty(), "Office measurement must not be persisted while privacy mode is active.");
        Assertions.assertEquals(0L, climateDataPointRepository.countByRoomId(officeRoom.getId()));
    }

    /**
     * Verifies that common-room measurements are always stored, independent of privacy rules.
     */
    @Test
    @DirtiesContext
    public void testCommonRoomClimateDataPointIsAlwaysStored() {
        Room commonRoom = createRoom("Common-A", RoomType.COMMON, 5);

        ClimateDataPoint dataPoint = createClimateDataPoint(commonRoom.getId());
        Optional<ClimateDataPoint> storedDataPoint = climateDataPointService.storeClimateDataPoint(dataPoint);

        Assertions.assertTrue(storedDataPoint.isPresent(), "Common-room measurement should always be persisted.");
        Assertions.assertFalse(storedDataPoint.get().isPrivacyMode(), "Common-room measurements should not be flagged with privacy mode.");
        Assertions.assertEquals(1L, climateDataPointRepository.countByRoomId(commonRoom.getId()));
    }

    /**
     * Creates and stores a room entity for tests.
     *
     * @param name room name
     * @param roomType room type
     * @param minOccupancy minimum occupancy threshold
     * @return persisted room
     */
    private Room createRoom(String name, RoomType roomType, int minOccupancy) {
        Room room = new Room();
        room.setName(name);
        room.setRoomType(roomType);
        room.setMinOccupancy(minOccupancy);
        room.setFloor(1);
        return roomRepository.save(room);
    }

    /**
     * Creates and stores a user assigned to a room.
     *
     * @param username unique username
     * @param roomId assigned room identifier
     * @return persisted user
     */
    private Userx createUser(String username, Long roomId) {
        Userx user = new Userx();
        user.setUsername(username);
        user.setPassword("passwd");
        user.setEnabled(true);
        user.setRoomId(roomId);
        return userxRepository.save(user);
    }

    /**
     * Creates and stores an absence entry.
     *
     * @param userId absent user identifier
     * @param startDate absence start timestamp
     * @param endDate absence end timestamp
     * @param type absence category
     * @return persisted absence
     */
    private Absence createAbsence(Long userId, LocalDateTime startDate, LocalDateTime endDate, AbsenceType type) {
        Absence absence = new Absence();
        absence.setUserId(userId);
        absence.setStartDate(startDate);
        absence.setEndDate(endDate);
        absence.setType(type);
        return absenceRepository.save(absence);
    }

    /**
     * Creates a climate data point with valid measurement values.
     *
     * @param roomId room identifier
     * @return initialized climate data point
     */
    private ClimateDataPoint createClimateDataPoint(Long roomId) {
        ClimateDataPoint dataPoint = new ClimateDataPoint();
        dataPoint.setRoomId(roomId);
        dataPoint.setTimestamp(LocalDateTime.now());
        dataPoint.setTemperature(22.4);
        dataPoint.setHumidity(41.0);
        dataPoint.setAirQuality(500);
        dataPoint.setPrivacyMode(false);
        return dataPoint;
    }
}

