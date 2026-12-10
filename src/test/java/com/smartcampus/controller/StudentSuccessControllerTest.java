package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.CampusReadinessDto;
import com.smartcampus.dto.StudentSuccessOverviewDto;
import com.smartcampus.entity.AcademicRiskLevel;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.StudentSuccessService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentSuccessController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class StudentSuccessControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentSuccessService studentSuccessService;

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanAccessOwnSuccessCenterButCannotInspectOtherStudents() throws Exception {
        when(studentSuccessService.getMySuccessDashboard(any())).thenReturn(sampleOverview(5L));

        mockMvc.perform(get("/api/success-center/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber").value("CS2024001"))
                .andExpect(jsonPath("$.riskLevel").value("LOW"));

        mockMvc.perform(get("/api/success-center/students/6"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanInspectAnyStudentSuccessDashboard() throws Exception {
        when(studentSuccessService.getStudentSuccessDashboard(eq(5L), any())).thenReturn(sampleOverview(5L));

        mockMvc.perform(get("/api/success-center/students/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Aarav Sharma"))
                .andExpect(jsonPath("$.readinessScore.normalizedScore").value(85.0));

        mockMvc.perform(get("/api/success-center/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyIsForbiddenFromSuccessCenterEndpointsAndPage() throws Exception {
        mockMvc.perform(get("/api/success-center/me"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/success-center/students/5"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestsReturn401ForApiAndRedirectForPage() throws Exception {
        mockMvc.perform(get("/api/success-center/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/success-center.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private StudentSuccessOverviewDto sampleOverview(Long id) {
        CampusReadinessDto readiness = new CampusReadinessDto();
        readiness.setNormalizedScore(85.0);
        readiness.setRawPointsEarned(68.0);
        readiness.setRawPointsPossible(80.0);
        readiness.setCategories(List.of());

        StudentSuccessOverviewDto dto = new StudentSuccessOverviewDto();
        dto.setStudentId(id);
        dto.setStudentName("Aarav Sharma");
        dto.setRollNumber("CS2024001");
        dto.setAttendanceAvailable(true);
        dto.setAttendancePercentage(88.0);
        dto.setMarksAvailable(true);
        dto.setAverageMarksPercentage(82.0);
        dto.setRiskLevel(AcademicRiskLevel.LOW);
        dto.setRiskReasons(List.of());
        dto.setRecommendations(List.of());
        dto.setReadinessScore(readiness);
        dto.setTimeline(List.of());
        return dto;
    }
}
