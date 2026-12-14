package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.ApplicationStatusUpdateDto;
import com.smartcampus.dto.PlacementApplicationDto;
import com.smartcampus.dto.PlacementCompanyDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.entity.DriveStatus;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.PlacementService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlacementController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class PlacementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlacementService placementService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanManageCompaniesDrivesAndApplicationStatus() throws Exception {
        when(placementService.getAllCompanies()).thenReturn(List.of(sampleCompany(1L)));
        when(placementService.createCompany(any(PlacementCompanyDto.class))).thenReturn(sampleCompany(1L));
        when(placementService.updateCompany(eq(1L), any(PlacementCompanyDto.class), any())).thenReturn(sampleCompany(1L));
        doNothing().when(placementService).deleteCompany(eq(1L), any());

        when(placementService.createDrive(any(PlacementDriveDto.class), any())).thenReturn(sampleDrive(10L));
        when(placementService.updateApplicationStatus(eq(50L), any(ApplicationStatusUpdateDto.class), any()))
                .thenReturn(sampleApplication(50L, ApplicationStatus.SHORTLISTED));

        mockMvc.perform(get("/api/placements/companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("Vertex Systems"));

        mockMvc.perform(post("/api/placements/companies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Vertex Systems\",\"location\":\"Bengaluru\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/placements/companies/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Vertex Systems\",\"location\":\"Bengaluru\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/placements/companies/1").with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/placements/drives")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDrivePayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobRole").value("Software Engineer"));

        mockMvc.perform(patch("/api/placements/applications/50/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanViewEligibleDrivesAndApplyButCannotManageCompaniesOrDrives() throws Exception {
        when(placementService.getDrives(any(), eq(false))).thenReturn(List.of(sampleDrive(10L)));
        when(placementService.getApplications(any(), any(), any(), any()))
                .thenReturn(List.of(sampleApplication(50L, ApplicationStatus.APPLIED)));
        when(placementService.applyToDrive(any(PlacementApplicationDto.class), any()))
                .thenReturn(sampleApplication(50L, ApplicationStatus.APPLIED));

        mockMvc.perform(get("/api/placements/drives"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobRole").value("Software Engineer"));

        mockMvc.perform(get("/api/placements/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("APPLIED"));

        mockMvc.perform(post("/api/placements/applications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driveId\":10,\"cgpa\":8.5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50));

        mockMvc.perform(get("/placements.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/placements/companies"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/placements/drives")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDrivePayload()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(patch("/api/placements/applications/50/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SELECTED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyIsForbiddenFromPlacementEndpoints() throws Exception {
        mockMvc.perform(get("/api/placements/drives"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/placements/applications"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void duplicateAndIneligibleApplicationsReturn409And400Json() throws Exception {
        when(placementService.applyToDrive(any(PlacementApplicationDto.class), any()))
                .thenThrow(new ConflictException("You have already applied to this placement drive"))
                .thenThrow(new BadRequestException("Application deadline has passed"));

        mockMvc.perform(post("/api/placements/applications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driveId\":10,\"cgpa\":8.5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(post("/api/placements/applications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driveId\":10,\"cgpa\":8.5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unauthenticatedRequestsReturn401ForApiAndRedirectForPage() throws Exception {
        mockMvc.perform(get("/api/placements/drives"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/placements.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private PlacementCompanyDto sampleCompany(Long id) {
        PlacementCompanyDto dto = new PlacementCompanyDto();
        dto.setId(id);
        dto.setCompanyName("Vertex Systems");
        dto.setLocation("Bengaluru");
        return dto;
    }

    private PlacementDriveDto sampleDrive(Long id) {
        PlacementDriveDto dto = new PlacementDriveDto();
        dto.setId(id);
        dto.setCompanyId(1L);
        dto.setCompanyName("Vertex Systems");
        dto.setJobRole("Software Engineer");
        dto.setEligibilityCriteria("Clear core courses");
        dto.setMinimumCgpa(7.0);
        dto.setEligibleDepartment("Computer Science");
        dto.setEligibleSemester(6);
        dto.setApplicationDeadline(LocalDate.now().plusDays(5));
        dto.setDriveDate(LocalDate.now().plusDays(10));
        dto.setStatus(DriveStatus.OPEN);
        return dto;
    }

    private PlacementApplicationDto sampleApplication(Long id, ApplicationStatus status) {
        PlacementApplicationDto dto = new PlacementApplicationDto();
        dto.setId(id);
        dto.setStudentId(5L);
        dto.setStudentName("Aarav Sharma");
        dto.setStudentRollNumber("CS2024001");
        dto.setDriveId(10L);
        dto.setCompanyName("Vertex Systems");
        dto.setJobRole("Software Engineer");
        dto.setApplicationDate(LocalDate.now());
        dto.setCgpa(8.5);
        dto.setStatus(status);
        return dto;
    }

    private String validDrivePayload() {
        return "{"
                + "\"companyId\":1,"
                + "\"jobRole\":\"Software Engineer\","
                + "\"eligibilityCriteria\":\"No backlogs\","
                + "\"minimumCgpa\":7.0,"
                + "\"eligibleDepartment\":\"Computer Science\","
                + "\"eligibleSemester\":6,"
                + "\"applicationDeadline\":\"2027-02-10\","
                + "\"driveDate\":\"2027-02-20\","
                + "\"status\":\"OPEN\""
                + "}";
    }
}
