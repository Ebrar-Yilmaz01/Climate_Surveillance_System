package at.qe.skeleton.services;

import at.qe.skeleton.dtos.RoomOccupancyDTO;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.repositories.AbsenceRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.UserxRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for computing room occupancy and privacy status.
 */
@Service
public class OccupancyService {

    private static final int DEFAULT_MIN_OCCUPANCY = 5;

    private final UserxRepository userxRepository;
    private final AbsenceRepository absenceRepository;
    private final RoomRepository roomRepository;

    /**
     * Creates a new occupancy service instance.
     *
     * @param userxRepository repository for users
     * @param absenceRepository repository for absences
     * @param roomRepository repository for rooms
     */
    public OccupancyService(UserxRepository userxRepository,
                            AbsenceRepository absenceRepository,
                            RoomRepository roomRepository) {
        this.userxRepository = userxRepository;
        this.absenceRepository = absenceRepository;
        this.roomRepository = roomRepository;
    }

    /**
     * Calculates the current occupancy of a room.
     *
     * The value is computed as: assigned users in room minus users that are
     * currently absent.
     *
     * @param roomId room identifier
     * @return current occupancy for the room
     */
    public int calculateCurrentOccupancy(Long roomId) {
        return calculateCurrentOccupancy(roomId, LocalDateTime.now());
    }

    /**
     * Calculates the occupancy of a room at a specific timestamp.
     *
     * @param roomId room identifier
     * @param timestamp timestamp to evaluate
     * @return occupancy for the room at the given timestamp
     */
    public int calculateCurrentOccupancy(Long roomId, LocalDateTime timestamp) {
        long assignedUsers = userxRepository.countByRoomId(roomId);
        long absentUsers = absenceRepository.countDistinctAbsentUsersInRoomAt(roomId, timestamp);
        return (int) Math.max(assignedUsers - absentUsers, 0);
    }

    /**
     * Determines whether privacy mode is active for a room.
     *
     * Privacy mode is only considered for office rooms. For office rooms it is
     * active if current occupancy is below the room's minimum occupancy threshold
     * (default threshold: 5).
     *
     * @param roomId room identifier
     * @return {@code true} if privacy mode is active, otherwise {@code false}
     */
    public boolean isPrivacyActive(Long roomId) {
        return isPrivacyActive(roomId, LocalDateTime.now());
    }

    /**
     * Determines whether privacy mode is active for a room at a specific timestamp.
     *
     * Privacy mode is only considered for office rooms. For office rooms it is
     * active if occupancy is below the room's minimum occupancy threshold
     * (default threshold: 5).
     *
     * @param roomId room identifier
     * @param timestamp timestamp to evaluate
     * @return {@code true} if privacy mode is active, otherwise {@code false}
     */
    public boolean isPrivacyActive(Long roomId, LocalDateTime timestamp) {
        Room room = roomRepository.findById(roomId).orElse(null);
        if (room == null) {
            return true;
        }
        if (room.getRoomType() == RoomType.COMMON) {
            return false;
        }

        int minOccupancy = room.getMinOccupancy() > 0 ? room.getMinOccupancy() : DEFAULT_MIN_OCCUPANCY;
        return calculateCurrentOccupancy(roomId, timestamp) < minOccupancy;
    }

    /**
     * Returns the current occupancy snapshot for all rooms.
     *
     * @return list of room occupancy DTOs
     */
    public List<RoomOccupancyDTO> getCurrentOccupancyForAllRooms() {
        return roomRepository.findAll().stream()
            .map(this::buildRoomOccupancy)
            .toList();
    }

    /**
     * Builds the occupancy DTO for a single room.
     *
     * @param room room entity
     * @return occupancy DTO including privacy status
     */
    private RoomOccupancyDTO buildRoomOccupancy(Room room) {
        int currentOccupancy = calculateCurrentOccupancy(room.getId());
        int minOccupancy = room.getMinOccupancy() > 0 ? room.getMinOccupancy() : DEFAULT_MIN_OCCUPANCY;
        boolean privacyActive = room.getRoomType() != RoomType.COMMON && currentOccupancy < minOccupancy;
        return new RoomOccupancyDTO(room.getId(), room.getMinOccupancy(), currentOccupancy, privacyActive);
    }
}
