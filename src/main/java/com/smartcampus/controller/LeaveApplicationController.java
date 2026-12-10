package com.smartcampus.controller;

import com.smartcampus.dto.LeaveApplicationDto;
import com.smartcampus.dto.LeaveImpactDto;
import com.smartcampus.dto.LeaveImpactRequestDto;
import com.smartcampus.dto.LeaveReviewDto;
import com.smartcampus.entity.LeaveStatus;
import com.smartcampus.service.LeaveApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveApplicationController {

    private final LeaveApplicationService leaveApplicationService;

    public LeaveApplicationController(LeaveApplicationService leaveApplicationService) {
        this.leaveApplicationService = leaveApplicationService;
    }

    @GetMapping
    public List<LeaveApplicationDto> getLeaves(
            @RequestParam(required = false) LeaveStatus status,
            Authentication authentication) {
        return leaveApplicationService.getLeaves(authentication, status);
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeaveApplicationDto> getLeaveById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(leaveApplicationService.getLeaveById(id, authentication));
    }

    @PostMapping
    public ResponseEntity<LeaveApplicationDto> applyLeave(
            @Valid @RequestBody LeaveApplicationDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveApplicationService.applyLeave(dto, authentication));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LeaveApplicationDto> updateLeave(
            @PathVariable Long id,
            @Valid @RequestBody LeaveApplicationDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(leaveApplicationService.updateLeave(id, dto, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLeave(
            @PathVariable Long id,
            Authentication authentication) {
        leaveApplicationService.deleteLeave(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/review")
    public ResponseEntity<LeaveApplicationDto> reviewLeave(
            @PathVariable Long id,
            @Valid @RequestBody LeaveReviewDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(leaveApplicationService.reviewLeave(id, dto, authentication));
    }

    @PostMapping("/impact-check")
    public ResponseEntity<LeaveImpactDto> checkLeaveImpact(
            @Valid @RequestBody LeaveImpactRequestDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(
                leaveApplicationService.checkLeaveImpact(dto.getStartDate(), dto.getEndDate(), authentication));
    }
}
