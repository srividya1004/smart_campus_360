package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.StudentDto;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.service.StudentService;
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

@WebMvcTest(StudentController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllStudentsReturnsDtoList() throws Exception {
        StudentDto dto = sampleDto(1L);
        when(studentService.getAllStudents(any())).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].rollNumber").value("CS2026-001"))
                .andExpect(jsonPath("$[0].joiningDate").value("2026-08-01"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanReadStudents() throws Exception {
        when(studentService.getAllStudents(any())).thenReturn(List.of(sampleDto(1L)));

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rollNumber").value("CS2026-001"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCannotCreateStudentReturns403Json() throws Exception {
        mockMvc.perform(post("/api/students")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.path").value("/api/students"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCannotDeleteStudentReturns403Json() throws Exception {
        mockMvc.perform(delete("/api/students/1").with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotReadAllStudentsReturns403Json() throws Exception {
        mockMvc.perform(get("/api/students"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void unauthenticatedApiRequestReturns401Json() throws Exception {
        mockMvc.perform(get("/api/students"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/students"));
    }

    @Test
    void unauthenticatedStudentsPageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/students.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentRoleCannotAccessStudentsOrFacultyPages() throws Exception {
        mockMvc.perform(get("/students.html"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/faculty.html"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyRoleCannotAccessStudentsOrFacultyPages() throws Exception {
        mockMvc.perform(get("/students.html"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/faculty.html"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rootAndIndexRedirectToLoginWhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
        mockMvc.perform(get("/index.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
        mockMvc.perform(get("/login.html")).andExpect(status().isOk());
        mockMvc.perform(get("/css/app.css")).andExpect(status().isOk());
        mockMvc.perform(get("/js/app.js")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void authenticatedUserCanAccessIndexPage() throws Exception {
        mockMvc.perform(get("/index.html")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getStudentByIdReturns404JsonWhenNotFound() throws Exception {
        when(studentService.getStudentById(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("Student not found with id: 99"));

        mockMvc.perform(get("/api/students/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Student not found with id: 99"))
                .andExpect(jsonPath("$.path").value("/api/students/99"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addStudentReturnsCreatedWhenValid() throws Exception {
        when(studentService.createStudent(any(StudentDto.class), any())).thenReturn(sampleDto(10L));

        mockMvc.perform(post("/api/students")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.rollNumber").value("CS2026-001"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addStudentWithoutCsrfReturns403Json() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Invalid or missing CSRF token"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addStudentReturns400ValidationErrorsWhenInvalid() throws Exception {
        String invalidPayload = """
                {
                  "rollNumber": "",
                  "name": "",
                  "email": "not-an-email",
                  "department": "",
                  "semester": 15
                }
                """;

        mockMvc.perform(post("/api/students")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.rollNumber").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.semester").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addStudentReturns409OnConflict() throws Exception {
        when(studentService.createStudent(any(StudentDto.class), any()))
                .thenThrow(new ConflictException("Roll number already exists"));

        mockMvc.perform(post("/api/students")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Roll number already exists"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStudentReturnsOk() throws Exception {
        when(studentService.updateStudent(eq(1L), any(StudentDto.class), any())).thenReturn(sampleDto(1L));

        mockMvc.perform(put("/api/students/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteStudentReturnsNoContent() throws Exception {
        doNothing().when(studentService).deleteStudent(eq(1L), any());

        mockMvc.perform(delete("/api/students/1").with(csrf()))
                .andExpect(status().isNoContent());
    }

    private String validPayload() {
        return """
                {
                  "rollNumber": "CS2026-001",
                  "name": "Aarav Patel",
                  "email": "aarav@example.edu",
                  "phone": "9876543210",
                  "department": "Computer Science",
                  "semester": 3,
                  "joiningDate": "2026-08-01"
                }
                """;
    }

    private StudentDto sampleDto(Long id) {
        StudentDto dto = new StudentDto();
        dto.setId(id);
        dto.setRollNumber("CS2026-001");
        dto.setName("Aarav Patel");
        dto.setEmail("aarav@example.edu");
        dto.setPhone("9876543210");
        dto.setDepartment("Computer Science");
        dto.setSemester(3);
        dto.setJoiningDate(LocalDate.of(2026, 8, 1));
        return dto;
    }
}
