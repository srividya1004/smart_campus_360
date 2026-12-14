package com.smartcampus.controller;

import com.smartcampus.dto.AttendanceDto;
import com.smartcampus.dto.AttendanceSummaryDto;
import com.smartcampus.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public List<AttendanceDto> getAttendanceRecords(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication authentication) {
        return attendanceService.getAttendanceRecords(authentication, studentId, subject, date);
    }

    @GetMapping("/summary")
    public List<AttendanceSummaryDto> getAttendanceSummary(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String subject,
            Authentication authentication) {
        return attendanceService.getAttendanceSummaries(authentication, studentId, subject);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AttendanceDto> getAttendanceById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(attendanceService.getAttendanceById(id, authentication));
    }

    @PostMapping
    public ResponseEntity<AttendanceDto> markAttendance(
            @Valid @RequestBody AttendanceDto attendanceDto,
            Authentication authentication) {
        AttendanceDto created = attendanceService.markAttendance(attendanceDto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AttendanceDto> updateAttendance(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceDto attendanceDto,
            Authentication authentication) {
        return ResponseEntity.ok(attendanceService.updateAttendance(id, attendanceDto, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAttendance(
            @PathVariable Long id,
            Authentication authentication) {
        attendanceService.deleteAttendance(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
