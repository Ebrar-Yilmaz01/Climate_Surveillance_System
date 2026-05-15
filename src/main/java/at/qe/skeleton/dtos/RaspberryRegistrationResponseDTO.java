package at.qe.skeleton.dtos;

/**
 * Data transfer object representing the result of a raspberry registration.
 *
 * @param raspberryId database identifier assigned to the raspberry
 * @param config optional configuration snapshot to apply immediately
 */
public record RaspberryRegistrationResponseDTO(
    Long raspberryId,
    RaspberryConfigDTO config
) {
}

