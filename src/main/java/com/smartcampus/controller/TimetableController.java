package com.smartcampus.controller;

import com.smartcampus.dto.TimetableEntryDto;
import com.smartcampus.service.TimetableService;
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

import java.time.DayOfWeek;
import java.util.List;

@RestController
@RequestMapping("/api/timetable")
public class TimetableController {

    private final TimetableService timetableService;

    public TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @GetMapping
    public List<TimetableEntryDto> getTimetable(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) DayOfWeek dayOfWeek,
            Authentication authentication) {
        return timetableService.getTimetable(authentication, department, semester, section, dayOfWeek);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TimetableEntryDto> getTimetableById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(timetableService.getTimetableById(id, authentication));
    }

    @PostMapping
    public ResponseEntity<TimetableEntryDto> createTimetableEntry(
            @Valid @RequestBody TimetableEntryDto dto,
            Authentication authentication) {
        TimetableEntryDto created = timetableService.createEntry(dto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TimetableEntryDto> updateTimetableEntry(
            @PathVariable Long id,
            @Valid @RequestBody TimetableEntryDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(timetableService.updateEntry(id, dto, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTimetableEntry(
            @PathVariable Long id,
            Authentication authentication) {
        timetableService.deleteEntry(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
