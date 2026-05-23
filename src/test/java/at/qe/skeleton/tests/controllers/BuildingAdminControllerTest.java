package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.BuildingAdminController;
import at.qe.skeleton.dtos.BuildingCreateDTO;
import at.qe.skeleton.dtos.DepartmentCreateDTO;
import at.qe.skeleton.dtos.RoomCreateDTO;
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
import at.qe.skeleton.services.UserxService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.List;
import java.util.Optional;

/**
 * MVC tests for {@link BuildingAdminController}.
 */
@WebMvcTest(BuildingAdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class BuildingAdminControllerTest {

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
    private BuildingRepository buildingRepository;

    @MockitoBean
    private DepartmentRepository departmentRepository;

    @MockitoBean
    private RoomRepository roomRepository;

    @MockitoBean
    private RaspberryChangeNotifyService raspberryChangeNotifyService;

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void getAllBuildings() throws Exception {
        Building building = new Building();
        building.setId(1L);
        building.setName("HQ");
        building.setAddress("Main St 1");

        Mockito.when(buildingRepository.findAll()).thenReturn(List.of(building));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/buildings"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(1L))
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].name").value("HQ"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void createBuilding() throws Exception {
        BuildingCreateDTO payload = new BuildingCreateDTO("Campus West", "Tech Road 5");

        Building saved = new Building();
        saved.setId(10L);
        saved.setName(payload.name());
        saved.setAddress(payload.address());

        Mockito.when(buildingRepository.save(ArgumentMatchers.any(Building.class))).thenReturn(saved);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/buildings")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isCreated())
            .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(10L))
            .andExpect(MockMvcResultMatchers.jsonPath("$.name").value("Campus West"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void createDepartmentBuildingMissing() throws Exception {
        DepartmentCreateDTO payload = new DepartmentCreateDTO("HR", 99L);

        Mockito.when(buildingRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/departments")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void createRoomSuccess() throws Exception {
        Long departmentId = 5L;
        Long buildingId = 2L;

        Department department = new Department();
        department.setId(departmentId);
        department.setName("IT");
        department.setBuildingId(buildingId);

        Building building = new Building();
        building.setId(buildingId);

        RoomCreateDTO payload = new RoomCreateDTO("R-201", RoomType.OFFICE, departmentId, 2, 5);

        Room saved = new Room();
        saved.setId(20L);
        saved.setName(payload.name());
        saved.setRoomType(payload.roomType());
        saved.setDepartmentId(payload.departmentId());
        saved.setFloor(payload.floor());
        saved.setMinOccupancy(payload.minOccupancy());

        Mockito.when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));
        Mockito.when(buildingRepository.findById(buildingId)).thenReturn(Optional.of(building));
        Mockito.when(roomRepository.save(ArgumentMatchers.any(Room.class))).thenReturn(saved);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/rooms")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isCreated())
            .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(20L))
            .andExpect(MockMvcResultMatchers.jsonPath("$.roomType").value("OFFICE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void updateRoomType() throws Exception {
        Long roomId = 30L;
        Room room = new Room();
        room.setId(roomId);
        room.setName("Common-1");
        room.setRoomType(RoomType.COMMON);
        room.setDepartmentId(1L);
        room.setFloor(0);
        room.setMinOccupancy(5);

        Mockito.when(roomRepository.findById(roomId)).thenReturn(Optional.of(room));
        Mockito.when(roomRepository.save(ArgumentMatchers.any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/admin/rooms/{id}/type", roomId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new RoomTypeDTO(RoomType.OFFICE))))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.roomType").value("OFFICE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void updateRoomDepartmentWithoutBuildingFails() throws Exception {
        Long roomId = 40L;
        Long departmentId = 9L;

        Room room = new Room();
        room.setId(roomId);

        Department department = new Department();
        department.setId(departmentId);
        department.setName("Support");
        department.setBuildingId(100L);

        RoomUpdateDTO payload = new RoomUpdateDTO("Support-01", RoomType.COMMON, departmentId, 1, 4);

        Mockito.when(roomRepository.findById(roomId)).thenReturn(Optional.of(room));
        Mockito.when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));
        Mockito.when(buildingRepository.findById(100L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/rooms/{id}", roomId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isNotFound());
    }
}


