package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.ExamResultDto;
import com.smartcampus.dto.ExaminationDto;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.ExamResultService;
import com.smartcampus.service.ExaminationService;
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

@WebMvcTest({ExaminationController.class, ExamResultController.class})
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class ExaminationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExaminationService examinationService;

    @MockitoBean
    private ExamResultService examResultService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanManageExaminationsAndResults() throws Exception {
        when(examinationService.getExaminations(any(), any(), any())).thenReturn(List.of(sampleExam(1L)));
        when(examinationService.createExamination(any(ExaminationDto.class), any())).thenReturn(sampleExam(1L));
        when(examinationService.updateExamination(eq(1L), any(ExaminationDto.class), any())).thenReturn(sampleExam(1L));
        doNothing().when(examinationService).deleteExamination(eq(1L), any());

        when(examResultService.enterMarks(any(ExamResultDto.class), any())).thenReturn(sampleResult(10L));
        doNothing().when(examResultService).deleteResult(eq(10L), any());

        mockMvc.perform(get("/api/examinations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].examName").value("Mid-Semester"));

        mockMvc.perform(post("/api/examinations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validExamPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maximumMarks").value(100));

        mockMvc.perform(put("/api/examinations/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validExamPayload()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/examinations/1").with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/exam-results")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":1,\"studentId\":5,\"marksObtained\":78}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resultStatus").value("PASS"));

        mockMvc.perform(delete("/api/exam-results/10").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanEnterMarksButCannotCreateExamsOrDeleteResults() throws Exception {
        when(examResultService.enterMarks(any(ExamResultDto.class), any())).thenReturn(sampleResult(10L));

        mockMvc.perform(post("/api/examinations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validExamPayload()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/exam-results")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":1,\"studentId\":5,\"marksObtained\":78}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/exam-results/10").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyDeniedWhenEnteringMarksForUnpermittedExam() throws Exception {
        when(examResultService.enterMarks(any(ExamResultDto.class), any()))
                .thenThrow(new AccessDeniedException("Not permitted"));

        mockMvc.perform(post("/api/exam-results")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":99,\"studentId\":5,\"marksObtained\":50}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanReadExamsResultsAndPageButCannotModify() throws Exception {
        when(examinationService.getExaminations(any(), any(), any())).thenReturn(List.of(sampleExam(1L)));
        when(examResultService.getResults(any(), any(), any())).thenReturn(List.of(sampleResult(10L)));

        mockMvc.perform(get("/examinations.html")).andExpect(status().isOk());
        mockMvc.perform(get("/api/examinations")).andExpect(status().isOk());
        mockMvc.perform(get("/api/exam-results")).andExpect(status().isOk());

        mockMvc.perform(post("/api/exam-results")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":1,\"studentId\":5,\"marksObtained\":90}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void validationAndConflictReturnConsistentJson() throws Exception {
        mockMvc.perform(post("/api/examinations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.examName").exists());

        when(examResultService.enterMarks(any(ExamResultDto.class), any()))
                .thenThrow(new ConflictException("Marks have already been entered"));

        mockMvc.perform(post("/api/exam-results")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":1,\"studentId\":5,\"marksObtained\":78}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void unauthenticatedRequestsReturn401OrLoginRedirect() throws Exception {
        mockMvc.perform(get("/api/examinations")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/exam-results")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/examinations.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private String validExamPayload() {
        return """
                {
                  "examName": "Mid-Semester",
                  "subject": "Database Systems",
                  "department": "Computer Science",
                  "semester": 3,
                  "examDate": "2026-12-20",
                  "startTime": "09:30",
                  "endTime": "12:30",
                  "maximumMarks": 100,
                  "passingMarks": 40
                }
                """;
    }

    private ExaminationDto sampleExam(Long id) {
        ExaminationDto dto = new ExaminationDto();
        dto.setId(id);
        dto.setExamName("Mid-Semester");
        dto.setSubject("Database Systems");
        dto.setDepartment("Computer Science");
        dto.setSemester(3);
        dto.setExamDate(LocalDate.of(2026, 12, 20));
        dto.setStartTime(LocalTime.of(9, 30));
        dto.setEndTime(LocalTime.of(12, 30));
        dto.setMaximumMarks(100);
        dto.setPassingMarks(40);
        return dto;
    }

    private ExamResultDto sampleResult(Long id) {
        ExamResultDto dto = new ExamResultDto();
        dto.setId(id);
        dto.setExamId(1L);
        dto.setExamName("Mid-Semester");
        dto.setSubject("Database Systems");
        dto.setStudentId(5L);
        dto.setStudentName("Aarav Patel");
        dto.setStudentRollNumber("CS2026-001");
        dto.setMaximumMarks(100);
        dto.setPassingMarks(40);
        dto.setMarksObtained(78.0);
        dto.setPercentage(78.0);
        dto.setResultStatus(ResultStatus.PASS);
        return dto;
    }
}
