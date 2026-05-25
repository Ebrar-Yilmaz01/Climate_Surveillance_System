package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.UserxController;
import at.qe.skeleton.dtos.UserxDTO;
import at.qe.skeleton.mappers.UserxMapper;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.model.UserxRole;
import at.qe.skeleton.services.AuthenticatedUserService;
import at.qe.skeleton.services.UserxService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.List;
import java.util.Set;

/**
 * MVC tests for {@link UserxController}.
 */
@WebMvcTest(UserxController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserxControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserxController userxController;

    @MockitoBean
    private UserxMapper userxMapper;

    @MockitoBean
    private AuthenticatedUserService authenticatedUserService;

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

    @Test
    void getCurrentUserReturnsMappedUser() throws Exception {
        Userx user = new Userx();
        user.setUsername("user1");
        user.setRoles(Set.of(UserxRole.SYSTEM_ADMIN));

        UserxDTO dto = new UserxDTO(1L, null, null, null, null, "user1", null, null, null, null, null, null, true, Set.of(UserxRole.SYSTEM_ADMIN));

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(userxMapper.mapTo(user)).thenReturn(dto);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/users/me"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.username").value("user1"));
    }

    @Test
    void isAuthenticatedReturnsUnauthorizedWithoutPrincipal() {
        Assertions.assertEquals(
            401,
            userxController.isAuthenticated(null).getStatusCode().value()
        );
        Assertions.assertEquals(
            "User not authenticated",
            userxController.isAuthenticated(null).getBody()
        );
    }

    @Test
    void isAuthenticatedReturnsUsernameWhenPresent() {
        UserDetails userDetails = new org.springframework.security.core.userdetails.User("alice", "pw", List.of());
        Assertions.assertEquals(
            200,
            userxController.isAuthenticated(userDetails).getStatusCode().value()
        );
        Assertions.assertEquals(
            "User is authenticated: alice",
            userxController.isAuthenticated(userDetails).getBody()
        );
    }
}
