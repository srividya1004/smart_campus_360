package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.TimetableEntryDto;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.TimetableService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalTime;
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

@WebMvcTest(TimetableController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class TimetableControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TimetableService timetableService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanManageTimetable() throws Exception {
        when(timetableService.getTimetable(any(), any(), any(), any(), any()))
                .thenReturn(List.of(sampleDto(1L)));
        when(timetableService.createEntry(any(TimetableEntryDto.class), any())).thenReturn(sampleDto(1L));
        when(timetableService.updateEntry(eq(1L), any(TimetableEntryDto.class), any())).thenReturn(sampleDto(1L));
        doNothing().when(timetableService).deleteEntry(eq(1L), any());

        mockMvc.perform(get("/api/timetable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subject").value("Algorithms"));

        mockMvc.perform(post("/api/timetable")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classroom").value("Room-101"));

        mockMvc.perform(put("/api/timetable/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(delete("/api/timetable/1").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void timetableConflictReturns409AndValidationReturns400() throws Exception {
        when(timetableService.createEntry(any(TimetableEntryDto.class), any()))
                .thenThrow(new ConflictException("Classroom conflict: Room-101 is already booked"));

        mockMvc.perform(post("/api/timetable")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Classroom conflict: Room-101 is already booked"));

        mockMvc.perform(post("/api/timetable")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"\",\"section\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.department").exists())
                .andExpect(jsonPath("$.fieldErrors.facultyId").exists());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanViewTimetableButCannotModify() throws Exception {
        when(timetableService.getTimetable(any(), any(), any(), any(), any()))
                .thenReturn(List.of(sampleDto(1L)));

        mockMvc.perform(get("/timetable.html")).andExpect(status().isOk());
        mockMvc.perform(get("/api/timetable")).andExpect(status().isOk());
        mockMvc.perform(post("/api/timetable")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanViewTimetableButCannotModify() throws Exception {
        when(timetableService.getTimetable(any(), any(), any(), any(), any()))
                .thenReturn(List.of(sampleDto(1L)));

        mockMvc.perform(get("/timetable.html")).andExpect(status().isOk());
        mockMvc.perform(get("/api/timetable")).andExpect(status().isOk());
        mockMvc.perform(delete("/api/timetable/1").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestsHandledCorrectly() throws Exception {
        mockMvc.perform(get("/api/timetable"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/timetable.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private String validPayload() {
        return """
                {
                  "department": "Computer Science",
                  "semester": 3,
                  "section": "A",
                  "subject": "Algorithms",
                  "facultyId": 1,
                  "classroom": "Room-101",
                  "dayOfWeek": "MONDAY",
                  "startTime": "09:00",
                  "endTime": "10:00"
                }
                """;
    }

    private TimetableEntryDto sampleDto(Long id) {
        TimetableEntryDto dto = new TimetableEntryDto();
        dto.setId(id);
        dto.setDepartment("Computer Science");
        dto.setSemester(3);
        dto.setSection("A");
        dto.setSubject("Algorithms");
        dto.setFacultyId(1L);
        dto.setFacultyName("Dr. Meera Nair");
        dto.setFacultyCode("FAC-001");
        dto.setClassroom("Room-101");
        dto.setDayOfWeek(DayOfWeek.MONDAY);
        dto.setStartTime(LocalTime.of(9, 0));
        dto.setEndTime(LocalTime.of(10, 0));
        return dto;
    }
}
