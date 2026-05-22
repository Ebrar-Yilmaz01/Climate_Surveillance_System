package at.qe.skeleton.services;

import at.qe.skeleton.dtos.ThresholdConfigDTO;
import at.qe.skeleton.dtos.TipCreateDTO;
import at.qe.skeleton.dtos.TipDTO;
import at.qe.skeleton.dtos.TipUpdateDTO;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.ThresholdConfig;
import at.qe.skeleton.model.Tip;
import at.qe.skeleton.model.TipCondition;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.ThresholdConfigRepository;
import at.qe.skeleton.repositories.TipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Service containing room threshold and recommendation tip management logic.
 */
@Service
public class ClimateConfigService {

    private final RoomRepository roomRepository;
    private final ThresholdConfigRepository thresholdConfigRepository;
    private final TipRepository tipRepository;
    private final RaspberryChangeNotifyService raspberryChangeNotifyService;

    /**
     * Creates a new climate configuration service.
     *
     * @param roomRepository repository used to validate room references
     * @param thresholdConfigRepository repository used to load and persist thresholds
     * @param tipRepository repository used to load and persist tips
     */
    public ClimateConfigService(RoomRepository roomRepository,
                                ThresholdConfigRepository thresholdConfigRepository,
                                TipRepository tipRepository,
                                RaspberryChangeNotifyService raspberryChangeNotifyService) {
        this.roomRepository = roomRepository;
        this.thresholdConfigRepository = thresholdConfigRepository;
        this.tipRepository = tipRepository;
        this.raspberryChangeNotifyService = raspberryChangeNotifyService;
    }

    /**
     * Loads the threshold configuration of one room.
     *
     * @param roomId target room id
     * @return mapped threshold DTO
     */
    public ThresholdConfigDTO getThresholds(Long roomId) {
        loadRoomOrThrow(roomId);
        ThresholdConfig thresholdConfig = thresholdConfigRepository.findByRoomId(roomId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Threshold configuration not found"));
        return mapThreshold(thresholdConfig);
    }

    /**
     * Creates or updates the threshold configuration of one room.
     *
     * @param roomId target room id
     * @param thresholdConfigDTO threshold values
     * @return persisted threshold DTO
     */
    public ThresholdConfigDTO upsertThresholds(Long roomId, ThresholdConfigDTO thresholdConfigDTO) {
        loadRoomOrThrow(roomId);
        validateThresholdRange(thresholdConfigDTO);

        ThresholdConfig thresholdConfig = thresholdConfigRepository.findByRoomId(roomId).orElseGet(ThresholdConfig::new);
        thresholdConfig.setRoomId(roomId);
        thresholdConfig.setTemperatureMax(thresholdConfigDTO.temperatureMax());
        thresholdConfig.setTemperatureMin(thresholdConfigDTO.temperatureMin());
        thresholdConfig.setHumidityMax(thresholdConfigDTO.humidityMax());
        thresholdConfig.setHumidityMin(thresholdConfigDTO.humidityMin());
        thresholdConfig.setAirQualityMax(thresholdConfigDTO.airQualityMax());
        thresholdConfig.setAirQualityMin(thresholdConfigDTO.airQualityMin());

        ThresholdConfig saved = thresholdConfigRepository.save(thresholdConfig);
        raspberryChangeNotifyService.notifyThresholdsForRoom(roomId);
        raspberryChangeNotifyService.notifyConfigForRoom(roomId);
        return mapThreshold(saved);
    }

    /**
     * Returns all configured recommendation tips.
     *
     * @return all tips as DTOs
     */
    public List<TipDTO> getTips() {
        return tipRepository.findAll().stream().map(this::mapTip).toList();
    }

    /**
     * Creates a new recommendation tip.
     *
     * @param tipCreateDTO payload with tip values
     * @return created tip DTO
     */
    public TipDTO createTip(TipCreateDTO tipCreateDTO) {
        Tip tip = new Tip();
        tip.setMeasurementType(tipCreateDTO.measurementType().name());
        tip.setCondition(tipCreateDTO.condition().name());
        tip.setMessage(tipCreateDTO.message());

        return mapTip(tipRepository.save(tip));
    }

    /**
     * Updates one recommendation tip.
     *
     * @param tipId identifier of the tip to update
     * @param tipUpdateDTO payload with updated values
     * @return updated tip DTO
     */
    public TipDTO updateTip(Long tipId, TipUpdateDTO tipUpdateDTO) {
        Tip existingTip = tipRepository.findById(tipId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tip not found"));

        existingTip.setMeasurementType(tipUpdateDTO.measurementType().name());
        existingTip.setCondition(tipUpdateDTO.condition().name());
        existingTip.setMessage(tipUpdateDTO.message());

        return mapTip(tipRepository.save(existingTip));
    }

    /**
     * Deletes one recommendation tip.
     *
     * @param tipId identifier of the tip to delete
     */
    public void deleteTip(Long tipId) {
        Tip existingTip = tipRepository.findById(tipId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tip not found"));
        tipRepository.delete(existingTip);
    }

    /**
     * Resolves and validates the given room id.
     *
     * @param roomId room identifier
     * @return existing room entity
     */
    private Room loadRoomOrThrow(Long roomId) {
        return roomRepository.findById(roomId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
    }

    /**
     * Maps a threshold entity to its DTO representation.
     *
     * @param thresholdConfig threshold entity
     * @return threshold DTO
     */
    private ThresholdConfigDTO mapThreshold(ThresholdConfig thresholdConfig) {
        return new ThresholdConfigDTO(
            thresholdConfig.getRoomId(),
            thresholdConfig.getTemperatureMax(),
            thresholdConfig.getTemperatureMin(),
            thresholdConfig.getHumidityMax(),
            thresholdConfig.getHumidityMin(),
            thresholdConfig.getAirQualityMax(),
            thresholdConfig.getAirQualityMin()
        );
    }

    /**
     * Maps a tip entity to its DTO representation.
     *
     * @param tip tip entity
     * @return tip DTO
     */
    private TipDTO mapTip(Tip tip) {
        return new TipDTO(
            tip.getId(),
            MeasurementType.valueOf(tip.getMeasurementType()),
            TipCondition.valueOf(tip.getCondition()),
            tip.getMessage()
        );
    }

    /**
     * Validates that optional minimum thresholds do not exceed their maximum values.
     *
     * @param thresholdConfigDTO threshold payload to validate
     */
    private void validateThresholdRange(ThresholdConfigDTO thresholdConfigDTO) {
        if (thresholdConfigDTO.temperatureMin() != null
            && thresholdConfigDTO.temperatureMin() > thresholdConfigDTO.temperatureMax()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "temperatureMin must be <= temperatureMax");
        }
        if (thresholdConfigDTO.humidityMin() != null
            && thresholdConfigDTO.humidityMin() > thresholdConfigDTO.humidityMax()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "humidityMin must be <= humidityMax");
        }
        if (thresholdConfigDTO.airQualityMin() != null
            && thresholdConfigDTO.airQualityMin() > thresholdConfigDTO.airQualityMax()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "airQualityMin must be <= airQualityMax");
        }
    }
}


