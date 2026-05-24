package at.qe.skeleton.services;

import at.qe.skeleton.exceptions.UsernameDuplicateException;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.Userx;
import java.util.Collection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.UserxRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Service for accessing and manipulating user data.
 *
 * This class is part of the skeleton project provided for students of the
 * course "Software Engineering" offered by Innsbruck University.
 */
@Service
public class UserxService {

    private final UserxRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticatedUserService authenticatedUserService;
    private final RoomRepository roomRepository;

    @Autowired
    public UserxService(UserxRepository userRepository, PasswordEncoder passwordEncoder,
                        AuthenticatedUserService authenticatedUserService, RoomRepository roomRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticatedUserService = authenticatedUserService;
        this.roomRepository = roomRepository;
    }
    
    /**
     * Returns a collection of all users.
     *
     * @return the userx collection
     */
    @PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
    public Collection<Userx> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Loads a single user identified by its id.
     *
     * @param id the id to search for
     * @return the user with the id
     */
    @PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
    public Optional<Userx> loadUser(Long id) {
        return userRepository.findById(id);
    }
    
    /**
     * Saves a user and applies security-related invariants.
     *
     * For new users this method validates unique usernames and hashes the password.
     * For existing users it keeps auditing metadata in sync and re-hashes passwords
     * whenever a clear text password is provided.
     *
     * @param user the user to save
     * @return the updated user
     */
    @PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
    public Userx saveUser(Userx user) {
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password must not be empty");
        }

        deriveDepartmentFromRoomIfMissing(user);

        if (user.isNew()) {
            if (userRepository.existsByUsername(user.getUsername())) {
                throw new UsernameDuplicateException("Username " + user.getUsername() + " not available");
            }
            if (!isPasswordEncoded(user.getPassword())) {
                user.setPassword(passwordEncoder.encode(user.getPassword()));
            }
            user.setCreateUser(authenticatedUserService.getAuthenticatedUser());
        } else {
            if (!isPasswordEncoded(user.getPassword())) {
                user.setPassword(passwordEncoder.encode(user.getPassword()));
            }
            user.setUpdateUser(authenticatedUserService.getAuthenticatedUser());
        }
        return userRepository.save(user);
    }

    /**
     * Soft-deletes the user by disabling the account.
     *
     * @param user the user to delete
     */
    @PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
    public void deleteUser(Userx user) {
        Optional<Userx> userOpt = userRepository.findById(user.getId());
        userOpt.ifPresent(existingUser -> {
            existingUser.setEnabled(false);
            existingUser.setUpdateUser(authenticatedUserService.getAuthenticatedUser());
            userRepository.save(existingUser);
        });
    }

    /**
     * Checks whether a password already contains a delegating password encoder id.
     *
     * @param password password value to inspect.
     * @return {@code true} if the password already appears to be encoded.
     */
    private boolean isPasswordEncoded(String password) {
        return password.startsWith("{") && password.contains("}");
    }

    /**
     * Keeps user room and department assignment consistent by inheriting the room's
     * department when the user has no department assigned yet.
     */
    private void deriveDepartmentFromRoomIfMissing(Userx user) {
        if (user.getDepartmentId() == null && user.getRoomId() != null) {
            Optional<Room> roomOpt = roomRepository.findById(user.getRoomId());
            roomOpt.map(Room::getDepartmentId).ifPresent(user::setDepartmentId);
        }
    }

    public Userx getUserByUsername(String username) {
        return userRepository.findFirstByUsername(username).orElse(null);
    }
}
