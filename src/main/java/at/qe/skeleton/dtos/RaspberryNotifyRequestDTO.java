package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object describing the target Raspberry endpoint for push notifications.
 *
 * @param baseUrl base URL of the Raspberry notify server
 */
public record RaspberryNotifyRequestDTO(
    @NotBlank
    String baseUrl
) {
}

