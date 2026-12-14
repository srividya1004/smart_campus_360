package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.AcademicDepartmentDto;
import com.smartcampus.dto.StudentAcademicDashboardDto;
import com.smartcampus.dto.SubjectDto;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.AcademicManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AcademicManagementController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class AcademicManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AcademicManagementService academicService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateDepartmentAndListSubjects() throws Exception {
        AcademicDepartmentDto dept = new AcademicDepartmentDto();
        dept.setId(1L);
        dept.setCode("CSE");
        dept.setName("Computer Science");

        when(academicService.createDepartment(any(), any())).thenReturn(dept);
        when(academicService.getSubjects(any(), any(), any(), any())).thenReturn(List.of(sampleSubject()));

        mockMvc.perform(post("/api/academics/departments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CSE\",\"name\":\"Computer Science\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("CSE"));

        mockMvc.perform(get("/api/academics/subjects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCode").value("CS501"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCannotManageSubjectsAndRequiresCsrf() throws Exception {
        mockMvc.perform(post("/api/academics/subjects")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectCode\":\"CS501\",\"subjectName\":\"DBMS\",\"department\":\"Computer Science\",\"semester\":5}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanReadOwnAcademicOverviewButCannotWriteMasterRecords() throws Exception {
        StudentAcademicDashboardDto dashboard = new StudentAcademicDashboardDto();
        dashboard.setRollNumber("01");
        dashboard.setStudentName("vidya");
        dashboard.setOverallAttendancePercentage(87.5);
        when(academicService.getStudentAcademicOverview(any())).thenReturn(dashboard);

        mockMvc.perform(get("/api/academics/student/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber").value("01"))
                .andExpect(jsonPath("$.overallAttendancePercentage").value(87.5));

        mockMvc.perform(post("/api/academics/enrollments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":1,\"subjectId\":1}"))
                .andExpect(status().isForbidden());
    }

    private SubjectDto sampleSubject() {
        SubjectDto dto = new SubjectDto();
        dto.setId(1L);
        dto.setSubjectCode("CS501");
        dto.setSubjectName("DBMS");
        dto.setDepartment("Computer Science");
        dto.setSemester(5);
        dto.setMaxInternalMarks(30);
        dto.setMaxExternalMarks(70);
        return dto;
    }
}
