package at.qe.skeleton.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Data transfer object representing the response after uploading sensor data.
 *
 * @param uploadedIds identifiers of persisted climate data points
 * @param alerts currently active alerts after threshold evaluation
 */
public record SensorDataUploadResponseDTO(
    @JsonProperty("uploaded_ids")
    List<Long> uploadedIds,
    List<AlertDTO> alerts
) {
}

