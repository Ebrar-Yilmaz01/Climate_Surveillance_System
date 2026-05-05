package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.RoleUpdateDTO;
import at.qe.skeleton.dtos.RoomAssignmentDTO;
import at.qe.skeleton.dtos.UserxCreateDTO;
import at.qe.skeleton.dtos.UserxDTO;
import at.qe.skeleton.dtos.UserxUpdateDTO;
import at.qe.skeleton.mappers.UserxCreateMapper;
import at.qe.skeleton.mappers.UserxMapper;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.services.UserxService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;

/**
 * REST controller exposing system-admin user management endpoints.
 *
 * This class is part of the skeleton project provided for students of the
* course "Software Engineering" offered by Innsbruck University.
 */
@Tag(name = "Admin Controller")
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
public class AdminController {

  private final UserxCreateMapper userCreateMapper;
  private final UserxMapper userMapper;
  private final UserxService userService;
  private final RoomRepository roomRepository;

  /**
   * Creates a new admin controller.
   *
   * @param userCreateMapper mapper for user creation payloads.
   * @param userMapper mapper for user responses.
   * @param userService user domain service.
   * @param roomRepository room repository for assignment validation.
   */
  public AdminController(UserxCreateMapper userCreateMapper, UserxMapper userMapper,
      UserxService userService, RoomRepository roomRepository) {
    this.userCreateMapper = userCreateMapper;
    this.userMapper = userMapper;
    this.userService = userService;
    this.roomRepository = roomRepository;
  }

  /**
   * GET all existing Users
   *
   * @return {@link ResponseEntity} with status {@code 200 (OK)} with a collection of all existing
   * users in the body
   */
  @Operation(summary = "Get all Users ", description = "Get all existing Users.")
  @ApiResponse(responseCode = "200", description = "All Users returned.")
  @ApiResponse(responseCode = "404", description = "No Users found.")
  @GetMapping
  public ResponseEntity<Collection<UserxDTO>> getAllUsers() {
    Collection<Userx> allUsers = userService.getAllUsers();
    List<UserxDTO> allUsersMapped = allUsers.stream().map(user -> userMapper.mapTo(user)).toList();
    return ResponseEntity.ok(allUsersMapped);
  }

  /**
   * GET one User
   *
   * @param id the id to search for
   * @return {@link ResponseEntity} with status {@code 200 (OK)} with the user of given id in the
   * body, or with status {@code 404} if no such user exists
   */
  @Operation(summary = "Get a User", description = "Get a User by id.")
  @ApiResponse(responseCode = "200", description = "The User found.")
  @ApiResponse(responseCode = "404", description = "No User found.")
  @GetMapping("/{id}")
  public ResponseEntity<UserxDTO> getUser(
      @Parameter(description = "The id of the User to get.") @PathVariable Long id) {
    Userx existingUserx = loadExistingUserOrThrow(id);
    return ResponseEntity.ok(userMapper.mapTo(existingUserx));
  }

  /**
   * Creates a user if the username is not yet used.
   *
   * @param userxDto the user tb created
   * @return {@link ResponseEntity} with status {@code 201 (Created)} with the newly created user in
   * the body, or with status {@code 409 (Conflict)} if the username is already in use
   */
  @Operation(summary = "Create User", description = "Create a new User.")
  @ApiResponse(responseCode = "201", description = "User created.")
  @ApiResponse(responseCode = "409", description = "User already exists.")
  @PostMapping
  public ResponseEntity<UserxDTO> createUser(@Valid @RequestBody UserxCreateDTO userxDto) {
    Userx user = userService.saveUser(userCreateMapper.mapFrom(userxDto));
    return ResponseEntity.status(HttpStatus.CREATED).body(userMapper.mapTo(user));
  }

  /**
   * Updates editable fields of an existing user.
   *
   * @param id       the id of the user to update
   * @param userxDto the updated user information
   * @return updated user representation
   */
  @Operation(summary = "Update User", description = "Update a User by id.")
  @ApiResponse(responseCode = "200", description = "The updated User.")
  @ApiResponse(responseCode = "404", description = "User not found.")
  @PutMapping("/{id}")
  public ResponseEntity<UserxDTO> updateUser(
      @Parameter(name = "id", description = "The id of the User to update.") @PathVariable Long id,
      @Parameter(name = "userxDto", description = "The User update payload.")
      @Valid @RequestBody UserxUpdateDTO userxDto) {
    Userx existingUserx = loadExistingUserOrThrow(id);

    if (userxDto.password() != null && !userxDto.password().isBlank()) {
      existingUserx.setPassword(userxDto.password());
    }
    existingUserx.setFirstName(userxDto.firstName());
    existingUserx.setLastName(userxDto.lastName());
    existingUserx.setEmail(userxDto.email());
    existingUserx.setPhone(userxDto.phone());
    existingUserx.setDepartmentId(userxDto.departmentId());
    if (userxDto.enabled() != null) {
      existingUserx.setEnabled(userxDto.enabled());
    }

    Userx savedUser = userService.saveUser(existingUserx);
    return ResponseEntity.ok(userMapper.mapTo(savedUser));
  }

  /**
   * Soft-deletes a user by setting {@code enabled=false}.
   *
   * @param id user identifier.
   * @return status {@code 204 (No Content)} when deletion succeeds.
   */
  @Operation(summary = "Delete User", description = "Delete a User by id.")
  @ApiResponse(responseCode = "204", description = "User deleted.")
  @ApiResponse(responseCode = "404", description = "User not found.")
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteUser(
      @Parameter(name = "id", description = "The id of the User to delete.") @PathVariable
      Long id) {
    Userx existingUserx = loadExistingUserOrThrow(id);
    userService.deleteUser(existingUserx);
    return ResponseEntity.noContent().build();
  }

  /**
   * Replaces roles of a user.
   *
   * @param id user identifier.
   * @param roleUpdateDTO role update payload.
   * @return updated user representation.
   */
  @Operation(summary = "Assign roles", description = "Replace user roles by id.")
  @ApiResponse(responseCode = "200", description = "Roles updated.")
  @ApiResponse(responseCode = "404", description = "User not found.")
  @PatchMapping("/{id}/roles")
  public ResponseEntity<UserxDTO> updateRoles(
      @Parameter(name = "id", description = "The id of the User to update roles for.") @PathVariable Long id,
      @Valid @RequestBody RoleUpdateDTO roleUpdateDTO) {
    Userx existingUserx = loadExistingUserOrThrow(id);
    existingUserx.setRoles(roleUpdateDTO.roles());
    Userx savedUser = userService.saveUser(existingUserx);
    return ResponseEntity.ok(userMapper.mapTo(savedUser));
  }

  /**
   * Assigns a room to a user.
   *
   * @param id user identifier.
   * @param roomAssignmentDTO room assignment payload.
   * @return updated user representation.
   */
  @Operation(summary = "Assign room", description = "Assign or clear a room for a user by id.")
  @ApiResponse(responseCode = "200", description = "Room assignment updated.")
  @ApiResponse(responseCode = "404", description = "User or room not found.")
  @PutMapping("/{id}/room")
  public ResponseEntity<UserxDTO> updateRoom(
      @Parameter(name = "id", description = "The id of the User to update room for.") @PathVariable Long id,
      @Valid @RequestBody RoomAssignmentDTO roomAssignmentDTO) {
    Userx existingUserx = loadExistingUserOrThrow(id);

    if (roomAssignmentDTO.roomId() != null && roomRepository.findById(roomAssignmentDTO.roomId()).isEmpty()) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
    }

    existingUserx.setRoomId(roomAssignmentDTO.roomId());
    Userx savedUser = userService.saveUser(existingUserx);
    return ResponseEntity.ok(userMapper.mapTo(savedUser));
  }

  /**
   * Loads a user and throws a {@code 404 (Not Found)} exception when absent.
   *
   * @param id user identifier.
   * @return existing user.
   */
  private Userx loadExistingUserOrThrow(@NotNull Long id) {
    return userService.loadUser(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
  }
}
