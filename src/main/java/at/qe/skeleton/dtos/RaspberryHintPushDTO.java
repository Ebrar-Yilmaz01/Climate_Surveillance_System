package at.qe.skeleton.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object describing a hint push request to a Raspberry.
 *
 * @param baseUrl base URL of the Raspberry notify server
 * @param hint hint payload to deliver
 */
public record RaspberryHintPushDTO(
    @NotBlank
    String baseUrl,
    @Valid
    @NotNull
    RaspberryHintDTO hint
) {
}
