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
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Service containing room threshold and recommendation tip management logic.
 */
@Service
@Slf4j
public class ClimateConfigService {

    private final RoomRepository roomRepository;
    private final ThresholdConfigRepository thresholdConfigRepository;
    private final TipRepository tipRepository;
    private final RaspberryChangeNotifyService raspberryChangeNotifyService;

    public ClimateConfigService(RoomRepository roomRepository,
                                ThresholdConfigRepository thresholdConfigRepository,
                                TipRepository tipRepository,
                                RaspberryChangeNotifyService raspberryChangeNotifyService) {
        this.roomRepository = roomRepository;
        this.thresholdConfigRepository = thresholdConfigRepository;
        this.tipRepository = tipRepository;
        this.raspberryChangeNotifyService = raspberryChangeNotifyService;
    }

    public ThresholdConfigDTO getThresholds(Long roomId) {
        loadRoomOrThrow(roomId);
        ThresholdConfig thresholdConfig = thresholdConfigRepository.findByRoomId(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Threshold configuration not found"));
        return mapThreshold(thresholdConfig);
    }

    public ThresholdConfigDTO upsertThresholds(Long roomId, ThresholdConfigDTO thresholdConfigDTO) {
        loadRoomOrThrow(roomId);
        validateThresholdRange(thresholdConfigDTO);

        ThresholdConfig thresholdConfig = thresholdConfigRepository.findByRoomId(roomId)
                .orElseGet(ThresholdConfig::new);

        thresholdConfig.setRoomId(roomId);
        thresholdConfig.setTemperatureMax(thresholdConfigDTO.temperatureMax());
        thresholdConfig.setTemperatureMin(thresholdConfigDTO.temperatureMin());
        thresholdConfig.setHumidityMax(thresholdConfigDTO.humidityMax());
        thresholdConfig.setHumidityMin(thresholdConfigDTO.humidityMin());
        thresholdConfig.setAirQualityMin(thresholdConfigDTO.airQualityMin());

        ThresholdConfig saved = thresholdConfigRepository.save(thresholdConfig);

        try {
            raspberryChangeNotifyService.notifyThresholdsForRoom(roomId);
            raspberryChangeNotifyService.notifyConfigForRoom(roomId);
        } catch (Exception e) {
            log.warn("Raspberry notify failed for room {}", roomId, e);
        }

        return mapThreshold(saved);
    }

    public List<TipDTO> getTips() {
        return tipRepository.findAll().stream().map(this::mapTip).toList();
    }

    public TipDTO createTip(TipCreateDTO tipCreateDTO) {
        Tip tip = new Tip();
        tip.setMeasurementType(tipCreateDTO.measurementType().name());
        tip.setCondition(tipCreateDTO.condition().name());
        tip.setMessage(tipCreateDTO.message());

        return mapTip(tipRepository.save(tip));
    }

    public TipDTO updateTip(Long tipId, TipUpdateDTO tipUpdateDTO) {
        Tip existingTip = tipRepository.findById(tipId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tip not found"));

        existingTip.setMeasurementType(tipUpdateDTO.measurementType().name());
        existingTip.setCondition(tipUpdateDTO.condition().name());
        existingTip.setMessage(tipUpdateDTO.message());

        return mapTip(tipRepository.save(existingTip));
    }

    public void deleteTip(Long tipId) {
        Tip existingTip = tipRepository.findById(tipId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tip not found"));
        tipRepository.delete(existingTip);
    }

    private Room loadRoomOrThrow(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
    }

    private ThresholdConfigDTO mapThreshold(ThresholdConfig thresholdConfig) {
        return new ThresholdConfigDTO(
                thresholdConfig.getRoomId(),
                thresholdConfig.getTemperatureMax(),
                thresholdConfig.getTemperatureMin(),
                thresholdConfig.getHumidityMax(),
                thresholdConfig.getHumidityMin(),
                thresholdConfig.getAirQualityMin()
        );
    }

    private TipDTO mapTip(Tip tip) {
        return new TipDTO(
                tip.getId(),
                MeasurementType.valueOf(tip.getMeasurementType()),
                TipCondition.valueOf(tip.getCondition()),
                tip.getMessage()
        );
    }

    private void validateThresholdRange(ThresholdConfigDTO thresholdConfigDTO) {
        if (thresholdConfigDTO.temperatureMin() != null
                && thresholdConfigDTO.temperatureMin() > thresholdConfigDTO.temperatureMax()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "temperatureMin must be <= temperatureMax");
        }
        if (thresholdConfigDTO.humidityMin() != null
                && thresholdConfigDTO.humidityMin() > thresholdConfigDTO.humidityMax()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "humidityMin must be <= humidityMax");
        }
    }
}