package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object used to create a building.
 *
 * @param name display name of the building.
 * @param address address of the building.
 */
public record BuildingCreateDTO(
    @NotBlank
    String name,
    String address
) {
}

