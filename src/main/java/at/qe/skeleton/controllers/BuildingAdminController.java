package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.BuildingCreateDTO;
import at.qe.skeleton.dtos.BuildingDTO;
import at.qe.skeleton.dtos.BuildingUpdateDTO;
import at.qe.skeleton.dtos.DepartmentCreateDTO;
import at.qe.skeleton.dtos.DepartmentDTO;
import at.qe.skeleton.dtos.RoomCreateDTO;
import at.qe.skeleton.dtos.RoomDTO;
import at.qe.skeleton.dtos.RoomTypeDTO;
import at.qe.skeleton.dtos.RoomUpdateDTO;
import at.qe.skeleton.model.Building;
import at.qe.skeleton.model.Department;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.repositories.BuildingRepository;
import at.qe.skeleton.repositories.DepartmentRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.services.RaspberryChangeNotifyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for managing building structure entities as a system administrator.
 *
 * It provides CRUD operations for buildings, departments and rooms, and an
 * endpoint for changing only the room type.
 */
@Tag(name = "Building Admin Controller")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
@Slf4j
public class BuildingAdminController {

    private final BuildingRepository buildingRepository;
    private final DepartmentRepository departmentRepository;
    private final RoomRepository roomRepository;
    private final RaspberryChangeNotifyService raspberryChangeNotifyService;

    /**
     * Creates a new building admin controller.
     *
     * @param buildingRepository repository used to persist and query buildings.
     * @param departmentRepository repository used to persist and query departments.
     * @param roomRepository repository used to persist and query rooms.
     */
    public BuildingAdminController(BuildingRepository buildingRepository,
                                   DepartmentRepository departmentRepository,
                                   RoomRepository roomRepository,
                                   RaspberryChangeNotifyService raspberryChangeNotifyService) {
        this.buildingRepository = buildingRepository;
        this.departmentRepository = departmentRepository;
        this.roomRepository = roomRepository;
        this.raspberryChangeNotifyService = raspberryChangeNotifyService;
    }

    /**
     * Returns all buildings.
     *
     * @return all buildings mapped to DTOs.
     */
    @Operation(summary = "Get all buildings")
    @ApiResponse(responseCode = "200", description = "Buildings returned.")
    @GetMapping("/buildings")
    public ResponseEntity<List<BuildingDTO>> getAllBuildings() {
        List<BuildingDTO> buildings = buildingRepository.findAll().stream()
            .map(this::mapBuilding)
            .toList();
        return ResponseEntity.ok(buildings);
    }

    /**
     * Creates a new building.
     *
     * @param buildingCreateDTO payload used to create the building.
     * @return created building DTO.
     */
    @Operation(summary = "Create building")
    @ApiResponse(responseCode = "201", description = "Building created.")
    @PostMapping("/buildings")
    public ResponseEntity<BuildingDTO> createBuilding(@Valid @RequestBody BuildingCreateDTO buildingCreateDTO) {
        Building building = new Building();
        building.setName(buildingCreateDTO.name());
        building.setAddress(buildingCreateDTO.address());

        Building savedBuilding = buildingRepository.save(building);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapBuilding(savedBuilding));
    }

    /**
     * Updates an existing building.
     *
     * @param id id of the building to update.
     * @param buildingUpdateDTO payload containing the updated values.
     * @return updated building DTO.
     */
    @Operation(summary = "Update building")
    @ApiResponse(responseCode = "200", description = "Building updated.")
    @ApiResponse(responseCode = "404", description = "Building not found.")
    @PutMapping("/buildings/{id}")
    public ResponseEntity<BuildingDTO> updateBuilding(@PathVariable Long id,
                                                      @Valid @RequestBody BuildingUpdateDTO buildingUpdateDTO) {
        Building existingBuilding = loadExistingBuildingOrThrow(id);
        existingBuilding.setName(buildingUpdateDTO.name());
        existingBuilding.setAddress(buildingUpdateDTO.address());

        Building savedBuilding = buildingRepository.save(existingBuilding);
        return ResponseEntity.ok(mapBuilding(savedBuilding));
    }

    /**
     * Returns all departments.
     *
     * @return all departments mapped to DTOs.
     */
    @Operation(summary = "Get all departments")
    @ApiResponse(responseCode = "200", description = "Departments returned.")
    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentDTO>> getAllDepartments() {
        List<DepartmentDTO> departments = departmentRepository.findAll().stream()
            .map(this::mapDepartment)
            .toList();
        return ResponseEntity.ok(departments);
    }

    /**
     * Creates a new department and links it to an existing building.
     *
     * @param departmentCreateDTO payload used to create the department.
     * @return created department DTO.
     */
    @Operation(summary = "Create department")
    @ApiResponse(responseCode = "201", description = "Department created.")
    @ApiResponse(responseCode = "404", description = "Referenced building not found.")
    @PostMapping("/departments")
    public ResponseEntity<DepartmentDTO> createDepartment(@Valid @RequestBody DepartmentCreateDTO departmentCreateDTO) {
        loadExistingBuildingOrThrow(departmentCreateDTO.buildingId());

        Department department = new Department();
        department.setName(departmentCreateDTO.name());
        department.setBuildingId(departmentCreateDTO.buildingId());

        Department savedDepartment = departmentRepository.save(department);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapDepartment(savedDepartment));
    }

    /**
     * Returns all rooms.
     *
     * @return all rooms mapped to DTOs.
     */
    @Operation(summary = "Get all rooms")
    @ApiResponse(responseCode = "200", description = "Rooms returned.")
    @GetMapping("/rooms")
    public ResponseEntity<List<RoomDTO>> getAllRooms() {
        List<RoomDTO> rooms = roomRepository.findAll().stream()
            .map(this::mapRoom)
            .toList();
        return ResponseEntity.ok(rooms);
    }

    /**
     * Creates a new room and links it to an existing department.
     *
     * @param roomCreateDTO payload used to create the room.
     * @return created room DTO.
     */
    @Operation(summary = "Create room")
    @ApiResponse(responseCode = "201", description = "Room created.")
    @ApiResponse(responseCode = "404", description = "Referenced department or building not found.")
    @PostMapping("/rooms")
    public ResponseEntity<RoomDTO> createRoom(@Valid @RequestBody RoomCreateDTO roomCreateDTO) {
        loadExistingDepartmentWithBuildingOrThrow(roomCreateDTO.departmentId());

        enforceMinOccupancy(roomCreateDTO.roomType(), roomCreateDTO.minOccupancy());

        Room room = new Room();
        room.setName(roomCreateDTO.name());
        room.setRoomType(roomCreateDTO.roomType());
        room.setDepartmentId(roomCreateDTO.departmentId());
        room.setFloor(roomCreateDTO.floor());
        room.setMinOccupancy(roomCreateDTO.minOccupancy());

        Room savedRoom = roomRepository.save(room);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapRoom(savedRoom));
    }

    /**
     * Updates an existing room.
     *
     * @param id id of the room to update.
     * @param roomUpdateDTO payload containing updated room values.
     * @return updated room DTO.
     */
    @Operation(summary = "Update room")
    @ApiResponse(responseCode = "200", description = "Room updated.")
    @ApiResponse(responseCode = "404", description = "Room, department or building not found.")
    @PutMapping("/rooms/{id}")
    public ResponseEntity<RoomDTO> updateRoom(@PathVariable Long id, @Valid @RequestBody RoomUpdateDTO roomUpdateDTO) {
        enforceMinOccupancy(roomUpdateDTO.roomType(), roomUpdateDTO.minOccupancy());

        Room existingRoom = loadExistingRoomOrThrow(id);
        loadExistingDepartmentWithBuildingOrThrow(roomUpdateDTO.departmentId());

        existingRoom.setName(roomUpdateDTO.name());
        existingRoom.setRoomType(roomUpdateDTO.roomType());
        existingRoom.setDepartmentId(roomUpdateDTO.departmentId());
        existingRoom.setFloor(roomUpdateDTO.floor());
        existingRoom.setMinOccupancy(roomUpdateDTO.minOccupancy());

        Room savedRoom = roomRepository.save(existingRoom);
        try {
            raspberryChangeNotifyService.notifyOccupancyForRoom(savedRoom.getId());
        } catch (Exception ex) {
            log.warn("Raspberry notify failed for room {}", savedRoom.getId(), ex);
        }
        return ResponseEntity.ok(mapRoom(savedRoom));
    }

    /**
     * Updates only the room type.
     *
     * @param id id of the room to update.
     * @param roomTypeDTO payload containing the new room type.
     * @return updated room DTO.
     */
    @Operation(summary = "Update room type")
    @ApiResponse(responseCode = "200", description = "Room type updated.")
    @ApiResponse(responseCode = "404", description = "Room not found.")
    @PatchMapping("/rooms/{id}/type")
    public ResponseEntity<RoomDTO> updateRoomType(@PathVariable Long id, @Valid @RequestBody RoomTypeDTO roomTypeDTO) {
        Room existingRoom = loadExistingRoomOrThrow(id);
        enforceMinOccupancy(roomTypeDTO.roomType(), existingRoom.getMinOccupancy());
        existingRoom.setRoomType(roomTypeDTO.roomType());

        Room savedRoom = roomRepository.save(existingRoom);
        try {
            raspberryChangeNotifyService.notifyOccupancyForRoom(savedRoom.getId());
        } catch (Exception ex) {
            log.warn("Raspberry notify failed for room {}", savedRoom.getId(), ex);
        }
        return ResponseEntity.ok(mapRoom(savedRoom));
    }

    /**
     * Soft-deletes an existing building.
     *
     * @param id id of the building to delete.
     * @return status {@code 204 (No Content)} when deletion succeeds.
     */
    @Operation(summary = "Delete building")
    @ApiResponse(responseCode = "204", description = "Building deleted.")
    @ApiResponse(responseCode = "404", description = "Building not found.")
    @DeleteMapping("/buildings/{id}")
    public ResponseEntity<Void> deleteBuilding(@PathVariable Long id) {
        Building existingBuilding = loadExistingBuildingOrThrow(id);
        existingBuilding.setEnabled(false);
        buildingRepository.save(existingBuilding);
        return ResponseEntity.noContent().build();
    }

    /**
     * Soft-deletes an existing department.
     *
     * @param id id of the department to delete.
     * @return status {@code 204 (No Content)} when deletion succeeds.
     */
    @Operation(summary = "Delete department")
    @ApiResponse(responseCode = "204", description = "Department deleted.")
    @ApiResponse(responseCode = "404", description = "Department not found.")
    @DeleteMapping("/departments/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {
        Department existingDepartment = departmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        existingDepartment.setEnabled(false);
        departmentRepository.save(existingDepartment);
        return ResponseEntity.noContent().build();
    }

    /**
     * Soft-deletes an existing room.
     *
     * @param id id of the room to delete.
     * @return status {@code 204 (No Content)} when deletion succeeds.
     */
    @Operation(summary = "Delete room")
    @ApiResponse(responseCode = "204", description = "Room deleted.")
    @ApiResponse(responseCode = "404", description = "Room not found.")
    @DeleteMapping("/rooms/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        Room existingRoom = loadExistingRoomOrThrow(id);
        existingRoom.setEnabled(false);
        roomRepository.save(existingRoom);
        return ResponseEntity.noContent().build();
    }

    /**
     * Maps a building entity to its DTO.
     *
     * @param building entity to map.
     * @return mapped DTO.
     */
    private BuildingDTO mapBuilding(Building building) {
        return new BuildingDTO(building.getId(), building.getName(), building.getAddress(), building.isEnabled());
    }

    /**
     * Maps a department entity to its DTO.
     *
     * @param department entity to map.
     * @return mapped DTO.
     */
    private DepartmentDTO mapDepartment(Department department) {
        return new DepartmentDTO(department.getId(), department.getName(), department.getBuildingId(), department.isEnabled());
    }

    /**
     * Maps a room entity to its DTO.
     *
     * @param room entity to map.
     * @return mapped DTO.
     */
    private RoomDTO mapRoom(Room room) {
        return new RoomDTO(
            room.getId(),
            room.getName(),
            room.getRoomType(),
            room.getDepartmentId(),
            room.getFloor(),
            room.getMinOccupancy(),
            room.isEnabled()
        );
    }

    /**
     * Loads a building or throws a 404 error.
     *
     * @param id id of the requested building.
     * @return existing building.
     */
    private Building loadExistingBuildingOrThrow(Long id) {
        return buildingRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Building not found"));
    }

    /**
     * Loads a department, verifies its building relation, and throws errors if invalid.
     *
     * @param id id of the requested department.
     * @return existing department.
     */
    private Department loadExistingDepartmentWithBuildingOrThrow(Long id) {
        Department department = departmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));

        if (department.getBuildingId() == null || buildingRepository.findById(department.getBuildingId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Department building not found");
        }

        return department;
    }

    /**
     * Loads a room or throws a 404 error.
     *
     * @param id id of the requested room.
     * @return existing room.
     */
    private Room loadExistingRoomOrThrow(Long id) {
        return roomRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
    }

    private void enforceMinOccupancy(RoomType roomType, int minOccupancy) {
        if (roomType == RoomType.OFFICE && minOccupancy < 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Office rooms require minOccupancy >= 5");
        }
    }
}
