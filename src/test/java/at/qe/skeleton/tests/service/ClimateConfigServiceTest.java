package at.qe.skeleton.tests.service;

import at.qe.skeleton.services.ClimateConfigService;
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
import at.qe.skeleton.services.RaspberryChangeNotifyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClimateConfigServiceTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private ThresholdConfigRepository thresholdConfigRepository;

    @Mock
    private TipRepository tipRepository;

    @Mock
    private RaspberryChangeNotifyService raspberryChangeNotifyService;

    @InjectMocks
    private ClimateConfigService climateConfigService;

    // ──────────────────────────────────────────────────────────────────────────
    // Shared test fixtures
    // ──────────────────────────────────────────────────────────────────────────

    private static final Long ROOM_ID = 1L;
    private static final Long TIP_ID  = 10L;

    private Room room;
    private ThresholdConfig thresholdConfig;
    private ThresholdConfigDTO validThresholdDTO;
    private Tip tip;

    @BeforeEach
    void setUp() {
        room = new Room();

        thresholdConfig = new ThresholdConfig();
        thresholdConfig.setRoomId(ROOM_ID);
        thresholdConfig.setTemperatureMin(18.0);
        thresholdConfig.setTemperatureMax(26.0);
        thresholdConfig.setHumidityMin(30.0);
        thresholdConfig.setHumidityMax(60.0);
        thresholdConfig.setAirQualityMin(0);
        thresholdConfig.setAirQualityMax(100);

        validThresholdDTO = new ThresholdConfigDTO(
                ROOM_ID,
                26.0, 18.0,
                60.0, 30.0,
                100, 0
        );

        tip = new Tip();
        tip.setId(TIP_ID);
        tip.setMeasurementType(MeasurementType.TEMPERATURE.name());
        tip.setCondition(TipCondition.TOO_HIGH.name());
        tip.setMessage("Öffne ein Fenster.");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // getThresholds
    // ──────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getThresholds()")
    class GetThresholds {

        @Test
        @DisplayName("gibt korrektes DTO zurück wenn Raum und Config existieren")
        void success() {
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
            when(thresholdConfigRepository.findByRoomId(ROOM_ID)).thenReturn(Optional.of(thresholdConfig));

            ThresholdConfigDTO result = climateConfigService.getThresholds(ROOM_ID);

            assertThat(result.roomId()).isEqualTo(ROOM_ID);
            assertThat(result.temperatureMin()).isEqualTo(18.0);
            assertThat(result.temperatureMax()).isEqualTo(26.0);
            assertThat(result.humidityMin()).isEqualTo(30.0);
            assertThat(result.humidityMax()).isEqualTo(60.0);
            assertThat(result.airQualityMin()).isEqualTo(0);
            assertThat(result.airQualityMax()).isEqualTo(100);
        }

        @Test
        @DisplayName("wirft 404 wenn Raum nicht existiert")
        void roomNotFound() {
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> climateConfigService.getThresholds(ROOM_ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));

            verifyNoInteractions(thresholdConfigRepository);
        }

        @Test
        @DisplayName("wirft 404 wenn ThresholdConfig für den Raum fehlt")
        void thresholdNotFound() {
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
            when(thresholdConfigRepository.findByRoomId(ROOM_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> climateConfigService.getThresholds(ROOM_ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // upsertThresholds
    // ──────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("upsertThresholds()")
    class UpsertThresholds {

        @Test
        @DisplayName("legt neue Config an wenn noch keine existiert")
        void createsNewConfig() {
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
            when(thresholdConfigRepository.findByRoomId(ROOM_ID)).thenReturn(Optional.empty());
            when(thresholdConfigRepository.save(any())).thenReturn(thresholdConfig);

            ThresholdConfigDTO result = climateConfigService.upsertThresholds(ROOM_ID, validThresholdDTO);

            assertThat(result.roomId()).isEqualTo(ROOM_ID);
            verify(thresholdConfigRepository).save(any(ThresholdConfig.class));
        }

        @Test
        @DisplayName("aktualisiert bestehende Config")
        void updatesExistingConfig() {
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
            when(thresholdConfigRepository.findByRoomId(ROOM_ID)).thenReturn(Optional.of(thresholdConfig));
            when(thresholdConfigRepository.save(any())).thenReturn(thresholdConfig);

            ThresholdConfigDTO result = climateConfigService.upsertThresholds(ROOM_ID, validThresholdDTO);

            assertThat(result.roomId()).isEqualTo(ROOM_ID);
            verify(thresholdConfigRepository).save(thresholdConfig);
        }

        @Test
        @DisplayName("wirft 404 wenn Raum nicht existiert")
        void roomNotFound() {
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> climateConfigService.upsertThresholds(ROOM_ID, validThresholdDTO))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));

            verifyNoInteractions(thresholdConfigRepository);
        }

        @Test
        @DisplayName("wirft 400 wenn temperatureMin > temperatureMax")
        void invalidTemperatureRange() {
            ThresholdConfigDTO invalid = new ThresholdConfigDTO(ROOM_ID, 20.0, 25.0, 60.0, 30.0, 100, 0);
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));

            assertThatThrownBy(() -> climateConfigService.upsertThresholds(ROOM_ID, invalid))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                        assertThat(rse.getReason()).contains("temperatureMin");
                    });
        }

        @Test
        @DisplayName("wirft 400 wenn humidityMin > humidityMax")
        void invalidHumidityRange() {
            ThresholdConfigDTO invalid = new ThresholdConfigDTO(ROOM_ID, 26.0, 18.0, 30.0, 60.0, 100, 0);
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));

            assertThatThrownBy(() -> climateConfigService.upsertThresholds(ROOM_ID, invalid))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                        assertThat(rse.getReason()).contains("humidityMin");
                    });
        }

        @Test
        @DisplayName("wirft 400 wenn airQualityMin > airQualityMax")
        void invalidAirQualityRange() {
            ThresholdConfigDTO invalid = new ThresholdConfigDTO(ROOM_ID, 26.0, 18.0, 60.0, 30.0, 50, 80);
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));

            assertThatThrownBy(() -> climateConfigService.upsertThresholds(ROOM_ID, invalid))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                        assertThat(rse.getReason()).contains("airQualityMin");
                    });
        }

        @Test
        @DisplayName("akzeptiert null für optionale Min-Werte")
        void nullMinValuesAreAccepted() {
            ThresholdConfigDTO withNulls = new ThresholdConfigDTO(ROOM_ID, 26.0, null, 60.0, null, 100, null);
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
            when(thresholdConfigRepository.findByRoomId(ROOM_ID)).thenReturn(Optional.of(thresholdConfig));
            when(thresholdConfigRepository.save(any())).thenReturn(thresholdConfig);

            // Keine Exception erwartet
            climateConfigService.upsertThresholds(ROOM_ID, withNulls);
            verify(thresholdConfigRepository).save(any());
        }

        @Test
        @DisplayName("akzeptiert Min == Max (Grenzwert)")
        void minEqualsMaxIsValid() {
            ThresholdConfigDTO boundary = new ThresholdConfigDTO(ROOM_ID, 22.0, 22.0, 50.0, 50.0, 50, 50);
            when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
            when(thresholdConfigRepository.findByRoomId(ROOM_ID)).thenReturn(Optional.of(thresholdConfig));
            when(thresholdConfigRepository.save(any())).thenReturn(thresholdConfig);

            climateConfigService.upsertThresholds(ROOM_ID, boundary);
            verify(thresholdConfigRepository).save(any());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // getTips
    // ──────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getTips()")
    class GetTips {

        @Test
        @DisplayName("gibt leere Liste zurück wenn keine Tips vorhanden")
        void emptyList() {
            when(tipRepository.findAll()).thenReturn(List.of());

            assertThat(climateConfigService.getTips()).isEmpty();
        }

        @Test
        @DisplayName("gibt alle Tips korrekt gemappt zurück")
        void returnsMappedTips() {
            when(tipRepository.findAll()).thenReturn(List.of(tip));

            List<TipDTO> result = climateConfigService.getTips();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).id()).isEqualTo(TIP_ID);
            assertThat(result.get(0).measurementType()).isEqualTo(MeasurementType.TEMPERATURE);
            assertThat(result.get(0).condition()).isEqualTo(TipCondition.TOO_HIGH);
            assertThat(result.get(0).message()).isEqualTo("Öffne ein Fenster.");
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // createTip
    // ──────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createTip()")
    class CreateTip {

        @Test
        @DisplayName("speichert Tip und gibt DTO zurück")
        void success() {
            TipCreateDTO createDTO = new TipCreateDTO(MeasurementType.TEMPERATURE, TipCondition.TOO_HIGH, "Öffne ein Fenster.");
            when(tipRepository.save(any())).thenReturn(tip);

            TipDTO result = climateConfigService.createTip(createDTO);

            assertThat(result.id()).isEqualTo(TIP_ID);
            assertThat(result.measurementType()).isEqualTo(MeasurementType.TEMPERATURE);
            assertThat(result.condition()).isEqualTo(TipCondition.TOO_HIGH);
            assertThat(result.message()).isEqualTo("Öffne ein Fenster.");

            verify(tipRepository).save(argThat(saved ->
                    saved.getMeasurementType().equals(MeasurementType.TEMPERATURE.name()) &&
                            saved.getCondition().equals(TipCondition.TOO_HIGH.name()) &&
                            saved.getMessage().equals("Öffne ein Fenster.")
            ));
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // updateTip
    // ──────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateTip()")
    class UpdateTip {

        @Test
        @DisplayName("aktualisiert vorhandenen Tip")
        void success() {
            TipUpdateDTO updateDTO = new TipUpdateDTO(MeasurementType.HUMIDITY, TipCondition.TOO_LOW, "Luftbefeuchter einschalten.");

            Tip updatedTip = new Tip();
            updatedTip.setId(TIP_ID);
            updatedTip.setMeasurementType(MeasurementType.HUMIDITY.name());
            updatedTip.setCondition(TipCondition.TOO_LOW.name());
            updatedTip.setMessage("Luftbefeuchter einschalten.");

            when(tipRepository.findById(TIP_ID)).thenReturn(Optional.of(tip));
            when(tipRepository.save(any())).thenReturn(updatedTip);

            TipDTO result = climateConfigService.updateTip(TIP_ID, updateDTO);

            assertThat(result.measurementType()).isEqualTo(MeasurementType.HUMIDITY);
            assertThat(result.condition()).isEqualTo(TipCondition.TOO_LOW);
            assertThat(result.message()).isEqualTo("Luftbefeuchter einschalten.");
        }

        @Test
        @DisplayName("wirft 404 wenn Tip nicht existiert")
        void tipNotFound() {
            TipUpdateDTO updateDTO = new TipUpdateDTO(MeasurementType.TEMPERATURE, TipCondition.TOO_HIGH, "Test");
            when(tipRepository.findById(TIP_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> climateConfigService.updateTip(TIP_ID, updateDTO))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));

            verify(tipRepository, never()).save(any());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // deleteTip
    // ──────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteTip()")
    class DeleteTip {

        @Test
        @DisplayName("löscht vorhandenen Tip")
        void success() {
            when(tipRepository.findById(TIP_ID)).thenReturn(Optional.of(tip));

            climateConfigService.deleteTip(TIP_ID);

            verify(tipRepository).delete(tip);
        }

        @Test
        @DisplayName("wirft 404 wenn Tip nicht existiert")
        void tipNotFound() {
            when(tipRepository.findById(TIP_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> climateConfigService.deleteTip(TIP_ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));

            verify(tipRepository, never()).delete(any());
        }
    }
}