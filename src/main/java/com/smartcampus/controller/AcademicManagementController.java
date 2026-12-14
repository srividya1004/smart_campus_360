package com.smartcampus.controller;

import com.smartcampus.dto.AcademicDepartmentDto;
import com.smartcampus.dto.AcademicSectionDto;
import com.smartcampus.dto.FacultySubjectAssignmentDto;
import com.smartcampus.dto.StudentAcademicDashboardDto;
import com.smartcampus.dto.StudentSubjectEnrollmentDto;
import com.smartcampus.dto.SubjectDto;
import com.smartcampus.service.AcademicManagementService;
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
@RequestMapping("/api/academics")
public class AcademicManagementController {

    private final AcademicManagementService academicService;

    public AcademicManagementController(AcademicManagementService academicService) {
        this.academicService = academicService;
    }

    // ---- Departments ----

    @GetMapping("/departments")
    public List<AcademicDepartmentDto> getDepartments(
            @RequestParam(required = false, defaultValue = "false") boolean activeOnly,
            Authentication authentication) {
        return academicService.getDepartments(authentication, activeOnly);
    }

    @PostMapping("/departments")
    public ResponseEntity<AcademicDepartmentDto> createDepartment(
            @Valid @RequestBody AcademicDepartmentDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(academicService.createDepartment(dto, authentication));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<AcademicDepartmentDto> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody AcademicDepartmentDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(academicService.updateDepartment(id, dto, authentication));
    }

    @DeleteMapping("/departments/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id, Authentication authentication) {
        academicService.deleteDepartment(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Semesters & Sections ----

    @GetMapping("/sections")
    public List<AcademicSectionDto> getSections(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer semester,
            Authentication authentication) {
        return academicService.getSections(authentication, departmentId, department, semester);
    }

    @PostMapping("/sections")
    public ResponseEntity<AcademicSectionDto> createSection(
            @Valid @RequestBody AcademicSectionDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(academicService.createSection(dto, authentication));
    }

    @PutMapping("/sections/{id}")
    public ResponseEntity<AcademicSectionDto> updateSection(
            @PathVariable Long id,
            @Valid @RequestBody AcademicSectionDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(academicService.updateSection(id, dto, authentication));
    }

    @DeleteMapping("/sections/{id}")
    public ResponseEntity<Void> deleteSection(@PathVariable Long id, Authentication authentication) {
        academicService.deleteSection(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Subjects ----

    @GetMapping("/subjects")
    public List<SubjectDto> getSubjects(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer semester,
            Authentication authentication) {
        return academicService.getSubjects(authentication, departmentId, department, semester);
    }

    @PostMapping("/subjects")
    public ResponseEntity<SubjectDto> createSubject(
            @Valid @RequestBody SubjectDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(academicService.createSubject(dto, authentication));
    }

    @PutMapping("/subjects/{id}")
    public ResponseEntity<SubjectDto> updateSubject(
            @PathVariable Long id,
            @Valid @RequestBody SubjectDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(academicService.updateSubject(id, dto, authentication));
    }

    @DeleteMapping("/subjects/{id}")
    public ResponseEntity<Void> deleteSubject(@PathVariable Long id, Authentication authentication) {
        academicService.deleteSubject(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Faculty Subject Assignments ----

    @GetMapping("/assignments")
    public List<FacultySubjectAssignmentDto> getAssignments(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(required = false) Long subjectId,
            Authentication authentication) {
        return academicService.getAssignments(authentication, departmentId, department, facultyId, subjectId);
    }

    @PostMapping("/assignments")
    public ResponseEntity<FacultySubjectAssignmentDto> assignSubject(
            @Valid @RequestBody FacultySubjectAssignmentDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(academicService.assignSubjectToFaculty(dto, authentication));
    }

    @DeleteMapping("/assignments/{id}")
    public ResponseEntity<Void> deleteAssignment(@PathVariable Long id, Authentication authentication) {
        academicService.deleteAssignment(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Student Subject Enrollments ----

    @GetMapping("/enrollments")
    public List<StudentSubjectEnrollmentDto> getEnrollments(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) Long studentId,
            Authentication authentication) {
        return academicService.getEnrollments(authentication, departmentId, department, subjectId, section, studentId);
    }

    @PostMapping("/enrollments")
    public ResponseEntity<StudentSubjectEnrollmentDto> enrollStudent(
            @Valid @RequestBody StudentSubjectEnrollmentDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(academicService.enrollStudent(dto, authentication));
    }

    @DeleteMapping("/enrollments/{id}")
    public ResponseEntity<Void> deleteEnrollment(@PathVariable Long id, Authentication authentication) {
        academicService.deleteEnrollment(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Student Academic Dashboard Overview ----

    @GetMapping("/student/overview")
    public ResponseEntity<StudentAcademicDashboardDto> getStudentAcademicOverview(Authentication authentication) {
        return ResponseEntity.ok(academicService.getStudentAcademicOverview(authentication));
    }
}
