package at.qe.skeleton.services;

import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.RoomRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Service for storing climate measurements with room privacy rules.
 */
@Service
public class ClimateDataPointService {

    private final ClimateDataPointRepository climateDataPointRepository;
    private final RoomRepository roomRepository;
    private final OccupancyService occupancyService;

    /**
     * Creates a new climate data service instance.
     *
     * @param climateDataPointRepository repository for climate points
     * @param roomRepository repository for rooms
     * @param occupancyService service used to evaluate privacy mode
     */
    public ClimateDataPointService(ClimateDataPointRepository climateDataPointRepository,
                                   RoomRepository roomRepository,
                                   OccupancyService occupancyService) {
        this.climateDataPointRepository = climateDataPointRepository;
        this.roomRepository = roomRepository;
        this.occupancyService = occupancyService;
    }

    /**
     * Stores a climate data point if the room privacy policy permits persistence.
     *
     * For office rooms, measurements are not stored while privacy mode is active.
     * For common rooms, measurements are always stored.
     *
     * @param dataPoint climate data point to store
     * @return persisted climate data point if stored, otherwise an empty optional
     */
    public Optional<ClimateDataPoint> storeClimateDataPoint(ClimateDataPoint dataPoint) {
        if (dataPoint == null || dataPoint.getRoomId() == null) {
            return Optional.empty();
        }

        Room room = roomRepository.findById(dataPoint.getRoomId()).orElse(null);
        if (room == null) {
            return Optional.empty();
        }

        if (room.getRoomType() == RoomType.COMMON) {
            dataPoint.setPrivacyMode(false);
            return Optional.of(climateDataPointRepository.save(dataPoint));
        }

        boolean privacyActive = occupancyService.isPrivacyActive(room.getId());
        dataPoint.setPrivacyMode(privacyActive);
        if (privacyActive) {
            return Optional.empty();
        }

        return Optional.of(climateDataPointRepository.save(dataPoint));
    }
}

