package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object used to update a building.
 *
 * @param name display name of the building.
 * @param address address of the building.
 */
public record BuildingUpdateDTO(
    @NotBlank
    String name,
    String address
) {
}

