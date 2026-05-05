package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.controllers.AdminController;
import at.qe.skeleton.dtos.RoleUpdateDTO;
import at.qe.skeleton.dtos.RoomAssignmentDTO;
import at.qe.skeleton.dtos.UserxCreateDTO;
import at.qe.skeleton.dtos.UserxDTO;
import at.qe.skeleton.dtos.UserxUpdateDTO;
import at.qe.skeleton.mappers.UserxCreateMapper;
import at.qe.skeleton.mappers.UserxMapper;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.model.UserxRole;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.services.UserxService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Some very basic tests for {@link AdminController}.
 *
 * This class is part of the skeleton project provided for students of the
 * course "Software Engineering" offered by the University of Innsbruck.
 */
@WebMvcTest(AdminController.class)
@AutoConfigureMockMvc(addFilters = false)
public class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private JwtConfig jwtConfig;

    @MockitoBean
    private UserxService userService;

    @MockitoBean
    private UserxMapper userMapper;

    @MockitoBean
    private UserxCreateMapper userCreateMapper;

    @MockitoBean
    private RoomRepository roomRepository;


    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void getAllUsers() throws Exception {
        Long id = 1L;
        String username = "testUser";
        Userx user1 = new Userx();
        user1.setId(id);
        user1.setUsername(username);
        user1.setFirstName("First");
        user1.setLastName("Last");
        List<Userx> users = List.of(user1);

        Mockito.when(userService.getAllUsers()).thenReturn(users);
        Mockito.when(userMapper.mapTo(Mockito.any(Userx.class))).thenReturn(new UserxDTO(
                id, null, null, null, null, "testUser", "First", "Last", null, null,
                null, null, false, null));


        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/users"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(id))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].username").value(username));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void getUserUserExists() throws Exception {
        Long id = 1L;
        String username = "testUser";
        Userx user1 = new Userx();
        user1.setId(id);
        user1.setUsername(username);
        user1.setFirstName("First");
        user1.setLastName("Last");
        Mockito.when(userService.loadUser(id)).thenReturn(Optional.of(user1));
        Mockito.when(userMapper.mapTo(user1)).thenReturn(new UserxDTO(id, null, null, null, null, username,
            "First", "Last", null, null, null, null, false, null));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/users/{id}", id))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(1L))
                .andExpect(MockMvcResultMatchers.jsonPath("$.username").value(username));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void getUserUserDoesNotExist() throws Exception {
        Mockito.when(userService.loadUser(1L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/users/1"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void createUserValidInput() throws Exception {
        Long id = 1L;
        String username = "newUser";
        String password = "password";
        String firstName = "first";
        String lastName = "last";
        String email = "new@example.com";
        Set<UserxRole> roles = Set.of(UserxRole.SYSTEM_ADMIN);
        boolean isEnabled = true;

        UserxCreateDTO newUser = new UserxCreateDTO(username, password, firstName, lastName, email, "", true, roles);
        Userx user = new Userx();
        user.setId(id);
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(email);
        user.setEnabled(isEnabled);

        Mockito.when(userCreateMapper.mapFrom(newUser)).thenReturn(user);
        Mockito.when(userService.saveUser(user)).thenReturn(user);
        Mockito.when(userMapper.mapTo(user)).thenReturn(new UserxDTO(id, null, null, null, null, username,
            firstName, lastName, email, "", null, null, isEnabled, roles));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/users")
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(newUser)))
                .andExpect(MockMvcResultMatchers.status().isCreated())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(1L))
                .andExpect(MockMvcResultMatchers.jsonPath("$.username").value(username));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void updateUser() throws Exception {
        Long id = 1L;
        Userx existingUser = new Userx();
        existingUser.setId(id);
        existingUser.setPassword("{bcrypt}hash");
        UserxUpdateDTO updateDTO = new UserxUpdateDTO("newPassword", "Updated", "User",
            "updated@example.com", "+431234", true, 11L);

        Mockito.when(userService.loadUser(id)).thenReturn(Optional.of(existingUser));
        Mockito.when(userService.saveUser(existingUser)).thenReturn(existingUser);
        Mockito.when(userMapper.mapTo(existingUser)).thenReturn(new UserxDTO(id, null, null, null, null,
            "testUser", "Updated", "User", "updated@example.com", "+431234", 11L, null, true,
            Set.of(UserxRole.SYSTEM_ADMIN)));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/users/{id}", id)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(updateDTO)))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.firstName").value("Updated"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void updateRoles() throws Exception {
        Long id = 1L;
        Userx existingUser = new Userx();
        existingUser.setId(id);
        existingUser.setPassword("{bcrypt}hash");
        RoleUpdateDTO roleUpdateDTO = new RoleUpdateDTO(Set.of(UserxRole.MANAGEMENT));

        Mockito.when(userService.loadUser(id)).thenReturn(Optional.of(existingUser));
        Mockito.when(userService.saveUser(existingUser)).thenReturn(existingUser);
        Mockito.when(userMapper.mapTo(existingUser)).thenReturn(new UserxDTO(id, null, null, null, null,
            "testUser", null, null, null, null, null, null, true, Set.of(UserxRole.MANAGEMENT)));

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/admin/users/{id}/roles", id)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(roleUpdateDTO)))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.roles.length()").value(1));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void updateRoom() throws Exception {
        Long id = 1L;
        Long roomId = 10L;
        Userx existingUser = new Userx();
        existingUser.setId(id);
        existingUser.setPassword("{bcrypt}hash");
        RoomAssignmentDTO roomAssignmentDTO = new RoomAssignmentDTO(roomId);

        Mockito.when(userService.loadUser(id)).thenReturn(Optional.of(existingUser));
        Mockito.when(roomRepository.findById(roomId)).thenReturn(Optional.of(new Room()));
        Mockito.when(userService.saveUser(existingUser)).thenReturn(existingUser);
        Mockito.when(userMapper.mapTo(existingUser)).thenReturn(new UserxDTO(id, null, null, null, null,
            "testUser", null, null, null, null, null, roomId, true, Set.of(UserxRole.SYSTEM_ADMIN)));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/users/{id}/room", id)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(roomAssignmentDTO)))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(roomId));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void deleteUserUserExists() throws Exception {
        Long id = 1L;
        String username = "newUser";
        Userx user = new Userx();
        user.setId(id);
        user.setUsername(username);

        Mockito.when(userService.loadUser(1L)).thenReturn(Optional.of(user));

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/admin/users/{id}", id)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(MockMvcResultMatchers.status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void deleteUserUserDoesNotExist() throws Exception {
        Long id = 1L;
        Mockito.when(userService.loadUser(id)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/admin/users/{id}", id)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

}
