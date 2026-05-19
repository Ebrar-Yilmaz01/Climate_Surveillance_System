package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.LoginRequestDTO;
import at.qe.skeleton.dtos.LoginResponseDTO;
import at.qe.skeleton.dtos.UserxDTO;
import at.qe.skeleton.mappers.UserxMapper;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.services.AuthenticationService;
import at.qe.skeleton.services.AuthenticatedUserService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for JWT-based authentication.
 *
 * Includes audit logging for login and logout events.
 */
@RestController
@RequestMapping("/api/auth")
@Slf4j
public class AuthController {

    private final AuthenticationService authenticationService;
    private final AuthenticatedUserService authenticatedUserService;
    private final UserxMapper userxMapper;

    /**
     * Creates an authentication controller.
     *
     * @param authenticationService authentication domain service.
     * @param authenticatedUserService helper for current user resolution.
     * @param userxMapper mapper from entity to DTO.
     */
    public AuthController(AuthenticationService authenticationService,
                          AuthenticatedUserService authenticatedUserService,
                          UserxMapper userxMapper) {
        this.authenticationService = authenticationService;
        this.authenticatedUserService = authenticatedUserService;
        this.userxMapper = userxMapper;
    }

    /**
     * Authenticates credentials and returns a JWT token.
     *
     * @param loginRequest request body containing username and password.
     * @return response containing the issued JWT token.
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequest) {
        Authentication authentication = authenticationService.authenticateLoginRequest(
            loginRequest.username(),
            loginRequest.password()
        );
        String token = authenticationService.generateToken(authentication);
        log.info("User login: username={}", loginRequest.username());
        return ResponseEntity.ok(new LoginResponseDTO(token));
    }

    /**
     * Returns the currently authenticated user.
     *
     * @return authenticated user representation.
     */
    @GetMapping("/me")
    public ResponseEntity<UserxDTO> me() {
        Userx authenticatedUser = authenticatedUserService.getAuthenticatedUser();
        if (authenticatedUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userxMapper.mapTo(authenticatedUser));
    }

    /**
     * Logs out the user by clearing the server-side security context.
     *
     * For JWT this is only a local cleanup because token invalidation is typically
     * handled on the client side or by token revocation infrastructure.
     *
     * @return confirmation message.
     */
    @PostMapping("/logout")
    public ResponseEntity<String> logout() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getName() != null) {
            log.info("User logout: username={}", authentication.getName());
        } else {
            log.info("User logout: anonymous");
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok("Logged out");
    }
}
