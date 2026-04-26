package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.AbsenceController;
import at.qe.skeleton.dtos.AbsenceCreateDTO;
import at.qe.skeleton.dtos.AbsenceDTO;
import at.qe.skeleton.dtos.AbsenceUpdateDTO;
import at.qe.skeleton.model.AbsenceType;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.services.AbsenceService;
import at.qe.skeleton.services.AuthenticatedUserService;
import at.qe.skeleton.services.UserxService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MVC tests for {@link AbsenceController}.
 */
@WebMvcTest(AbsenceController.class)
@AutoConfigureMockMvc(addFilters = false)
class AbsenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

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

    @MockitoBean
    private AuthenticatedUserService authenticatedUserService;

    @MockitoBean
    private AbsenceService absenceService;

    /**
     * Verifies that an authenticated employee can load their own absences.
     */
    @Test
    @WithMockUser(username = "employee", authorities = {"EMPLOYEE"})
    void getOwnAbsencesReturnsOwnAbsenceList() throws Exception {
        Userx user = createUser();
        AbsenceDTO absence = new AbsenceDTO(100L,
            LocalDateTime.of(2026, 4, 20, 8, 0),
            LocalDateTime.of(2026, 4, 20, 17, 0),
            AbsenceType.VACATION);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(absenceService.getAbsencesForUser(7L)).thenReturn(List.of(absence));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/absences"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(100L))
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].type").value("VACATION"));
    }

    /**
     * Verifies that an authenticated employee can create an own absence.
     */
    @Test
    @WithMockUser(username = "employee", authorities = {"EMPLOYEE"})
    void createOwnAbsenceReturnsCreatedAbsence() throws Exception {
        Userx user = createUser();
        AbsenceDTO created = new AbsenceDTO(101L,
            LocalDateTime.of(2026, 4, 21, 8, 0),
            LocalDateTime.of(2026, 4, 21, 17, 0),
            AbsenceType.SICK_LEAVE);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(absenceService.createAbsence(Mockito.eq(7L), Mockito.any(AbsenceCreateDTO.class))).thenReturn(created);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/user/absences")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "startDate": "2026-04-21T08:00:00",
                      "endDate": "2026-04-21T17:00:00",
                      "type": "SICK_LEAVE"
                    }
                    """))
            .andExpect(MockMvcResultMatchers.status().isCreated())
            .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(101L))
            .andExpect(MockMvcResultMatchers.jsonPath("$.type").value("SICK_LEAVE"));
    }

    /**
     * Verifies that an authenticated employee can update an own absence.
     */
    @Test
    @WithMockUser(username = "employee", authorities = {"EMPLOYEE"})
    void updateOwnAbsenceReturnsUpdatedAbsence() throws Exception {
        Userx user = createUser();
        AbsenceDTO updated = new AbsenceDTO(101L,
            LocalDateTime.of(2026, 4, 22, 8, 0),
            LocalDateTime.of(2026, 4, 22, 12, 0),
            AbsenceType.OTHER);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(absenceService.updateAbsence(Mockito.eq(7L), Mockito.eq(101L), Mockito.any(AbsenceUpdateDTO.class)))
            .thenReturn(updated);

        mockMvc.perform(MockMvcRequestBuilders.put("/api/user/absences/101")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "startDate": "2026-04-22T08:00:00",
                      "endDate": "2026-04-22T12:00:00",
                      "type": "OTHER"
                    }
                    """))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(101L))
            .andExpect(MockMvcResultMatchers.jsonPath("$.type").value("OTHER"));
    }

    /**
     * Verifies that an authenticated employee can delete an own absence.
     */
    @Test
    @WithMockUser(username = "employee", authorities = {"EMPLOYEE"})
    void deleteOwnAbsenceReturnsNoContent() throws Exception {
        Userx user = createUser();
        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/user/absences/101"))
            .andExpect(MockMvcResultMatchers.status().isNoContent());

        Mockito.verify(absenceService).deleteAbsence(7L, 101L);
    }

    /**
     * Creates a user fixture.
     *
     * @return configured user
     */
    private Userx createUser() {
        Userx user = new Userx();
        user.setId(7L);
        return user;
    }
}


