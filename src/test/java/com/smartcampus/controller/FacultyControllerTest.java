package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.FacultyDto;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.service.FacultyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FacultyController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class FacultyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FacultyService facultyService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanReadAllFaculty() throws Exception {
        when(facultyService.getAllFaculty(any())).thenReturn(List.of(sampleDto(1L)));

        mockMvc.perform(get("/api/faculty"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].facultyId").value("FAC-001"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanReadOwnProfileButCannotListFacultyDirectory() throws Exception {
        when(facultyService.getMyProfile(any())).thenReturn(sampleDto(1L));

        mockMvc.perform(get("/api/faculty"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/faculty/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Dr. Meera Nair"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCannotCreateFacultyReturns403Json() throws Exception {
        mockMvc.perform(post("/api/faculty")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotAccessFacultyApiOrPage() throws Exception {
        mockMvc.perform(get("/api/faculty"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/faculty.html"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedFacultyRequestsHandledCorrectly() throws Exception {
        mockMvc.perform(get("/api/faculty"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/faculty.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateUpdateAndDeleteFaculty() throws Exception {
        when(facultyService.createFaculty(any(FacultyDto.class), any())).thenReturn(sampleDto(5L));
        when(facultyService.updateFaculty(eq(5L), any(FacultyDto.class), any())).thenReturn(sampleDto(5L));
        doNothing().when(facultyService).deleteFaculty(eq(5L), any());

        mockMvc.perform(post("/api/faculty")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));

        mockMvc.perform(put("/api/faculty/5")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facultyId").value("FAC-001"));

        mockMvc.perform(delete("/api/faculty/5").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createFacultyValidationAndConflictReturnStructuredJson() throws Exception {
        mockMvc.perform(post("/api/faculty")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facultyId\":\"\",\"name\":\"\",\"email\":\"bad\",\"department\":\"\",\"designation\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.facultyId").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());

        when(facultyService.createFaculty(any(FacultyDto.class), any()))
                .thenThrow(new ConflictException("Faculty ID already exists"));

        mockMvc.perform(post("/api/faculty")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getMissingFacultyReturns404Json() throws Exception {
        when(facultyService.getFacultyById(eq(404L), any()))
                .thenThrow(new ResourceNotFoundException("Faculty member not found with id: 404"));

        mockMvc.perform(get("/api/faculty/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private String validPayload() {
        return """
                {
                  "facultyId": "FAC-001",
                  "name": "Dr. Meera Nair",
                  "email": "meera@smartcampus.edu",
                  "phone": "9876543210",
                  "department": "Computer Science",
                  "designation": "Professor",
                  "joiningDate": "2024-07-15",
                  "status": "ACTIVE"
                }
                """;
    }

    private FacultyDto sampleDto(Long id) {
        FacultyDto dto = new FacultyDto();
        dto.setId(id);
        dto.setFacultyId("FAC-001");
        dto.setName("Dr. Meera Nair");
        dto.setEmail("meera@smartcampus.edu");
        dto.setPhone("9876543210");
        dto.setDepartment("Computer Science");
        dto.setDesignation("Professor");
        dto.setJoiningDate(LocalDate.of(2024, 7, 15));
        dto.setStatus(FacultyStatus.ACTIVE);
        return dto;
    }
}
