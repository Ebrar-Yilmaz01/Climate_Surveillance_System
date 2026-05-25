package at.qe.skeleton.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Data transfer object representing the response after uploading sensor data.
 *
 * @param uploadedIds raspberry-local identifiers for accepted measurements
 * @param alerts currently active alerts after threshold evaluation
 */
public record SensorDataUploadResponseDTO(
    @JsonProperty("uploaded_ids")
    List<Integer> uploadedIds,
    List<AlertDTO> alerts
) {
}

