package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.AuthController;
import at.qe.skeleton.dtos.LoginRequestDTO;
import at.qe.skeleton.dtos.UserxDTO;
import at.qe.skeleton.mappers.UserxMapper;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.model.UserxRole;
import at.qe.skeleton.services.AuthenticationService;
import at.qe.skeleton.services.AuthenticatedUserService;
import at.qe.skeleton.services.UserxService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.Set;

/**
 * MVC tests for {@link AuthController}.
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationService authenticationService;

    @MockitoBean
    private AuthenticatedUserService authenticatedUserService;

    @MockitoBean
    private UserxMapper userxMapper;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private JwtConfig jwtConfig;

    @MockitoBean
    private TokenAuthenticationFilter tokenAuthenticationFilter;

    @MockitoBean
    private UserxService userxService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginReturnsToken() throws Exception {
        LoginRequestDTO payload = new LoginRequestDTO("user", "pw");
        Authentication authentication = Mockito.mock(Authentication.class);

        Mockito.when(authenticationService.authenticateLoginRequest("user", "pw")).thenReturn(authentication);
        Mockito.when(authenticationService.generateToken(authentication)).thenReturn("jwt-token");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.token").value("jwt-token"));
    }

    @Test
    void meReturnsUnauthorizedWhenMissingUser() throws Exception {
        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/auth/me"))
            .andExpect(MockMvcResultMatchers.status().isUnauthorized());
    }

    @Test
    void meReturnsMappedUser() throws Exception {
        Userx user = new Userx();
        user.setUsername("user1");
        user.setRoles(Set.of(UserxRole.SYSTEM_ADMIN));

        UserxDTO dto = new UserxDTO(1L, null, null, null, null, "user1", null, null, null, null, null, null, true, Set.of(UserxRole.SYSTEM_ADMIN));

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(userxMapper.mapTo(user)).thenReturn(dto);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/auth/me"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.username").value("user1"));
    }

    @Test
    void logoutClearsSecurityContext() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user1", null));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/logout"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.content().string("Logged out"));

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void logoutWithoutAuthenticationStillSucceeds() throws Exception {
        SecurityContextHolder.clearContext();

        mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/logout"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.content().string("Logged out"));
    }
}

