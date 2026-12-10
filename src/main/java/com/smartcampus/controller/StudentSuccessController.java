package com.smartcampus.controller;

import com.smartcampus.dto.StudentSuccessOverviewDto;
import com.smartcampus.service.StudentSuccessService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/success-center")
public class StudentSuccessController {

    private final StudentSuccessService studentSuccessService;

    public StudentSuccessController(StudentSuccessService studentSuccessService) {
        this.studentSuccessService = studentSuccessService;
    }

    @GetMapping("/me")
    public ResponseEntity<StudentSuccessOverviewDto> getMySuccessDashboard(Authentication authentication) {
        return ResponseEntity.ok(studentSuccessService.getMySuccessDashboard(authentication));
    }

    @GetMapping("/students/{studentId}")
    public ResponseEntity<StudentSuccessOverviewDto> getStudentSuccessDashboard(
            @PathVariable Long studentId,
            Authentication authentication) {
        return ResponseEntity.ok(studentSuccessService.getStudentSuccessDashboard(studentId, authentication));
    }
}
