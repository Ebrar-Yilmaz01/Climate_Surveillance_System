package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object representing a raspberry registration request.
 *
 * @param deviceId unique device identifier reported by the raspberry
 * @param roomId optional room identifier suggested during registration
 */
public record RaspberryRegistrationDTO(
    @NotBlank
    String deviceId,
    Long roomId
) {
}

