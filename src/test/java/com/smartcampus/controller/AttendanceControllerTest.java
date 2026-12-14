package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.AttendanceDto;
import com.smartcampus.dto.AttendanceSummaryDto;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.AttendanceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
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

@WebMvcTest(AttendanceController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class AttendanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AttendanceService attendanceService;

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanMarkUpdateAndViewAttendance() throws Exception {
        when(attendanceService.getAttendanceRecords(any(), any(), any(), any()))
                .thenReturn(List.of(sampleDto(10L)));
        when(attendanceService.markAttendance(any(AttendanceDto.class), any()))
                .thenReturn(sampleDto(10L));
        when(attendanceService.updateAttendance(eq(10L), any(AttendanceDto.class), any()))
                .thenReturn(sampleDto(10L));

        mockMvc.perform(get("/api/attendance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].status").value("PRESENT"));

        mockMvc.perform(post("/api/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subject").value("Data Structures"));

        mockMvc.perform(put("/api/attendance/10")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCannotDeleteAttendanceReturns403Json() throws Exception {
        mockMvc.perform(delete("/api/attendance/10").with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanDeleteAttendanceAndViewSummary() throws Exception {
        doNothing().when(attendanceService).deleteAttendance(eq(10L), any());
        when(attendanceService.getAttendanceSummaries(any(), any(), any()))
                .thenReturn(List.of(new AttendanceSummaryDto(
                        1L, "CS2026-001", "Aarav Patel", "Computer Science", 4, 3, 1, 0, 100.0)));

        mockMvc.perform(get("/api/attendance/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attendancePercentage").value(100.0));

        mockMvc.perform(delete("/api/attendance/10").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanReadOwnAttendanceAndPageButCannotMarkOrDelete() throws Exception {
        when(attendanceService.getAttendanceRecords(any(), any(), any(), any()))
                .thenReturn(List.of(sampleDto(10L)));
        when(attendanceService.getAttendanceSummaries(any(), any(), any()))
                .thenReturn(List.of(new AttendanceSummaryDto(
                        1L, "CS2026-001", "Aarav Patel", "Computer Science", 2, 1, 0, 1, 50.0)));

        mockMvc.perform(get("/attendance.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/attendance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        mockMvc.perform(get("/api/attendance/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attendancePercentage").value(50.0));

        mockMvc.perform(post("/api/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(delete("/api/attendance/10").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentDeniedWhenServiceBlocksOtherStudentAccess() throws Exception {
        when(attendanceService.getAttendanceRecords(any(), eq(99L), any(), any()))
                .thenThrow(new AccessDeniedException("Students can view only their own attendance records"));

        mockMvc.perform(get("/api/attendance?studentId=99"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unauthenticatedAttendanceRequestsHandledProperly() throws Exception {
        mockMvc.perform(get("/api/attendance"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/attendance.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void duplicateAndInvalidAttendanceReturnStructuredJsonErrors() throws Exception {
        mockMvc.perform(post("/api/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.studentId").exists())
                .andExpect(jsonPath("$.fieldErrors.facultyId").exists())
                .andExpect(jsonPath("$.fieldErrors.date").exists())
                .andExpect(jsonPath("$.fieldErrors.subject").exists())
                .andExpect(jsonPath("$.fieldErrors.status").exists());

        when(attendanceService.markAttendance(any(AttendanceDto.class), any()))
                .thenThrow(new ConflictException("Attendance already exists for this student, subject, and date"));

        mockMvc.perform(post("/api/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    private String validPayload() {
        return """
                {
                  "studentId": 1,
                  "facultyId": 2,
                  "date": "2026-12-09",
                  "subject": "Data Structures",
                  "status": "PRESENT"
                }
                """;
    }

    private AttendanceDto sampleDto(Long id) {
        AttendanceDto dto = new AttendanceDto();
        dto.setId(id);
        dto.setStudentId(1L);
        dto.setStudentName("Aarav Patel");
        dto.setStudentRollNumber("CS2026-001");
        dto.setFacultyId(2L);
        dto.setFacultyName("Dr. Meera Nair");
        dto.setFacultyCode("FAC-001");
        dto.setDate(LocalDate.of(2026, 12, 9));
        dto.setSubject("Data Structures");
        dto.setStatus(AttendanceStatus.PRESENT);
        return dto;
    }
}
