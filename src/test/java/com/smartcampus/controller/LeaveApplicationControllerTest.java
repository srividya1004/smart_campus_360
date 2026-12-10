package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.LeaveApplicationDto;
import com.smartcampus.dto.LeaveImpactDto;
import com.smartcampus.dto.LeaveReviewDto;
import com.smartcampus.entity.LeaveApplicantRole;
import com.smartcampus.entity.LeaveStatus;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.LeaveApplicationService;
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

@WebMvcTest(LeaveApplicationController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class LeaveApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LeaveApplicationService leaveApplicationService;

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanCheckImpactSubmitEditDeleteOwnLeaveButCannotReview() throws Exception {
        when(leaveApplicationService.getLeaves(any(), any())).thenReturn(List.of(sampleLeave(1L, LeaveStatus.PENDING)));
        when(leaveApplicationService.applyLeave(any(LeaveApplicationDto.class), any()))
                .thenReturn(sampleLeave(1L, LeaveStatus.PENDING));
        when(leaveApplicationService.updateLeave(eq(1L), any(LeaveApplicationDto.class), any()))
                .thenReturn(sampleLeave(1L, LeaveStatus.PENDING));
        doNothing().when(leaveApplicationService).deleteLeave(eq(1L), any());

        LeaveImpactDto impact = new LeaveImpactDto();
        impact.setApplicantRole(LeaveApplicantRole.STUDENT);
        impact.setRequestedDays(2);
        impact.setTimetableAvailable(true);
        impact.setAttendanceAvailable(true);
        impact.setAffectedClassCount(3);
        impact.setProjectedAttendancePercentage(71.5);
        impact.setBelowThresholdWarning(true);
        when(leaveApplicationService.checkLeaveImpact(any(), any(), any())).thenReturn(impact);

        mockMvc.perform(get("/api/leaves"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        mockMvc.perform(post("/api/leaves/impact-check")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"2027-02-10\",\"endDate\":\"2027-02-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.belowThresholdWarning").value(true));

        mockMvc.perform(post("/api/leaves")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLeavePayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/leaves/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLeavePayload()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/leaves/1").with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(patch("/api/leaves/1/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanApplyAndCheckImpactButCannotReview() throws Exception {
        when(leaveApplicationService.applyLeave(any(LeaveApplicationDto.class), any()))
                .thenReturn(sampleLeave(2L, LeaveStatus.PENDING));

        mockMvc.perform(post("/api/leaves")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLeavePayload()))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/leaves/2/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanReviewLeavesAndCannotApplyOrReceiveValidationErrors() throws Exception {
        when(leaveApplicationService.reviewLeave(eq(1L), any(LeaveReviewDto.class), any()))
                .thenReturn(sampleLeave(1L, LeaveStatus.APPROVED))
                .thenThrow(new BadRequestException("Leave application has already been reviewed"));

        mockMvc.perform(patch("/api/leaves/1/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"adminRemarks\":\"Granted\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(patch("/api/leaves/1/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/leaves")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLeavePayload()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void blankLeaveReasonReturns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/leaves")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"2027-02-10\",\"endDate\":\"2027-02-11\",\"reason\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unauthenticatedRequestsReturn401ForApiAndRedirectForPage() throws Exception {
        mockMvc.perform(get("/api/leaves"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/leave.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private LeaveApplicationDto sampleLeave(Long id, LeaveStatus status) {
        LeaveApplicationDto dto = new LeaveApplicationDto();
        dto.setId(id);
        dto.setApplicantUsername("student1");
        dto.setApplicantName("Aarav Sharma");
        dto.setApplicantRole(LeaveApplicantRole.STUDENT);
        dto.setStartDate(LocalDate.now().plusDays(5));
        dto.setEndDate(LocalDate.now().plusDays(6));
        dto.setTotalDays(2);
        dto.setReason("Medical leave");
        dto.setStatus(status);
        dto.setAppliedDate(LocalDate.now());
        return dto;
    }

    private String validLeavePayload() {
        return "{\"startDate\":\"2027-02-10\",\"endDate\":\"2027-02-11\",\"reason\":\"Medical consultation\"}";
    }
}
