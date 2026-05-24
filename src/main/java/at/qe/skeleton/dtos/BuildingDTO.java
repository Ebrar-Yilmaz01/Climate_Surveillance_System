package at.qe.skeleton.dtos;

/**
 * Data transfer object representing a building in admin responses.
 *
 * @param id unique identifier of the building.
 * @param name display name of the building.
 * @param address address of the building.
 * @param enabled whether the building is active.
 */
public record BuildingDTO(
    Long id,
    String name,
    String address,
    boolean enabled
) {
}
