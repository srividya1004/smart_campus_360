package com.smartcampus.controller;

import com.smartcampus.dto.StudentDto;
import com.smartcampus.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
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
@RequestMapping("/api/students")
@CrossOrigin(origins = "*")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    public List<StudentDto> getAllStudents(Authentication authentication) {
        return studentService.getAllStudents(authentication);
    }

    @GetMapping("/me")
    public ResponseEntity<StudentDto> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(studentService.getMyProfile(authentication));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StudentDto> getStudentById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(studentService.getStudentById(id, authentication));
    }

    @PostMapping
    public ResponseEntity<StudentDto> addStudent(
            @Valid @RequestBody StudentDto studentDto,
            Authentication authentication) {
        StudentDto created = studentService.createStudent(studentDto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StudentDto> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentDto studentDto,
            Authentication authentication) {
        return ResponseEntity.ok(studentService.updateStudent(id, studentDto, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(
            @PathVariable Long id,
            Authentication authentication) {
        studentService.deleteStudent(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
