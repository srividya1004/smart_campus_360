package com.smartcampus.controller;

import com.smartcampus.dto.FacultyDto;
import com.smartcampus.service.FacultyService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/faculty")
public class FacultyController {

    private final FacultyService facultyService;

    public FacultyController(FacultyService facultyService) {
        this.facultyService = facultyService;
    }

    @GetMapping
    public List<FacultyDto> getAllFaculty(Authentication authentication) {
        return facultyService.getAllFaculty(authentication);
    }

    @GetMapping("/me")
    public ResponseEntity<FacultyDto> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(facultyService.getMyProfile(authentication));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FacultyDto> getFacultyById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(facultyService.getFacultyById(id, authentication));
    }

    @PostMapping
    public ResponseEntity<FacultyDto> createFaculty(
            @Valid @RequestBody FacultyDto facultyDto,
            Authentication authentication) {
        FacultyDto created = facultyService.createFaculty(facultyDto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FacultyDto> updateFaculty(
            @PathVariable Long id,
            @Valid @RequestBody FacultyDto facultyDto,
            Authentication authentication) {
        return ResponseEntity.ok(facultyService.updateFaculty(id, facultyDto, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFaculty(
            @PathVariable Long id,
            Authentication authentication) {
        facultyService.deleteFaculty(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
