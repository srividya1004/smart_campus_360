package com.smartcampus.controller;

import com.smartcampus.dto.ExaminationDto;
import com.smartcampus.service.ExaminationService;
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
@RequestMapping("/api/examinations")
public class ExaminationController {

    private final ExaminationService examinationService;

    public ExaminationController(ExaminationService examinationService) {
        this.examinationService = examinationService;
    }

    @GetMapping
    public List<ExaminationDto> getExaminations(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer semester,
            Authentication authentication) {
        return examinationService.getExaminations(authentication, department, semester);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExaminationDto> getExaminationById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(examinationService.getExaminationById(id, authentication));
    }

    @PostMapping
    public ResponseEntity<ExaminationDto> createExamination(
            @Valid @RequestBody ExaminationDto dto,
            Authentication authentication) {
        ExaminationDto created = examinationService.createExamination(dto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExaminationDto> updateExamination(
            @PathVariable Long id,
            @Valid @RequestBody ExaminationDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(examinationService.updateExamination(id, dto, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExamination(
            @PathVariable Long id,
            Authentication authentication) {
        examinationService.deleteExamination(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
