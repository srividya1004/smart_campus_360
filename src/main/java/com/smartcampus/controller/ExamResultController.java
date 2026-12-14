package com.smartcampus.controller;

import com.smartcampus.dto.ExamResultDto;
import com.smartcampus.service.ExamResultService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/exam-results")
public class ExamResultController {

    private final ExamResultService examResultService;

    public ExamResultController(ExamResultService examResultService) {
        this.examResultService = examResultService;
    }

    @GetMapping
    public List<ExamResultDto> getResults(
            @RequestParam(required = false) Long examId,
            @RequestParam(required = false) Long studentId,
            Authentication authentication) {
        return examResultService.getResults(authentication, examId, studentId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExamResultDto> getResultById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(examResultService.getResultById(id, authentication));
    }

    @PostMapping
    public ResponseEntity<ExamResultDto> enterMarks(
            @Valid @RequestBody ExamResultDto dto,
            Authentication authentication) {
        ExamResultDto created = examResultService.enterMarks(dto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExamResultDto> updateMarks(
            @PathVariable Long id,
            @Valid @RequestBody ExamResultDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(examResultService.updateMarks(id, dto, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResult(
            @PathVariable Long id,
            Authentication authentication) {
        examResultService.deleteResult(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
