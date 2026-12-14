package com.smartcampus.controller;

import com.smartcampus.dto.DriveSkillRequirementDto;
import com.smartcampus.dto.LearningProgressUpdateDto;
import com.smartcampus.dto.LearningResourceDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.dto.PlacementGapAnalysisDto;
import com.smartcampus.dto.RoleAssessmentSubmitDto;
import com.smartcampus.dto.RoleGapHistorySummaryDto;
import com.smartcampus.dto.RoleGapResultDto;
import com.smartcampus.dto.RoleQuestionStudentDto;
import com.smartcampus.dto.StudentResourceProgressDto;
import com.smartcampus.dto.StudentSkillAssessmentDto;
import com.smartcampus.dto.TargetRoleSummaryDto;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.TargetJobRole;
import com.smartcampus.service.PlacementGapService;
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
@RequestMapping("/api/placement-gap")
public class PlacementGapController {

    private final PlacementGapService placementGapService;

    public PlacementGapController(PlacementGapService placementGapService) {
        this.placementGapService = placementGapService;
    }

    // ---- Role-Based Gap Analyzer (Target Roles, Role Questions, Assessments & History) ----

    @GetMapping("/roles")
    public List<TargetRoleSummaryDto> getTargetRoles() {
        return placementGapService.getTargetRoles();
    }

    @GetMapping("/roles/{role}/questions")
    public List<RoleQuestionStudentDto> getRoleQuestions(@PathVariable TargetJobRole role) {
        return placementGapService.getRoleQuestions(role);
    }

    @PostMapping("/roles/{role}/assess")
    public ResponseEntity<RoleGapResultDto> assessTargetRole(
            @PathVariable TargetJobRole role,
            @Valid @RequestBody RoleAssessmentSubmitDto submission,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(placementGapService.assessTargetRole(role, submission, authentication));
    }

    @GetMapping("/assessments/me")
    public List<RoleGapHistorySummaryDto> getMyRoleAssessmentHistory(Authentication authentication) {
        return placementGapService.getMyRoleAssessmentHistory(authentication);
    }

    @GetMapping("/assessments/{id}")
    public ResponseEntity<RoleGapResultDto> getMyRoleAssessmentDetail(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(placementGapService.getMyRoleAssessmentDetail(id, authentication));
    }

    // ---- Drives listing for requirement setup & gap analysis ----

    @GetMapping("/drives")
    public List<PlacementDriveDto> getAvailableDrives() {
        return placementGapService.getAvailableDrives();
    }

    // ---- Student Skill Assessments ----

    @GetMapping("/skills/me")
    public List<StudentSkillAssessmentDto> getMySkills(Authentication authentication) {
        return placementGapService.getMySkills(authentication);
    }

    @PostMapping("/skills/me")
    public ResponseEntity<StudentSkillAssessmentDto> createMySkill(
            @Valid @RequestBody StudentSkillAssessmentDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(placementGapService.createMySkill(dto, authentication));
    }

    @PutMapping("/skills/me/{id}")
    public ResponseEntity<StudentSkillAssessmentDto> updateMySkill(
            @PathVariable Long id,
            @Valid @RequestBody StudentSkillAssessmentDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(placementGapService.updateMySkill(id, dto, authentication));
    }

    @DeleteMapping("/skills/me/{id}")
    public ResponseEntity<Void> deleteMySkill(
            @PathVariable Long id,
            Authentication authentication) {
        placementGapService.deleteMySkill(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Drive Skill Requirements (Admin & Faculty) ----

    @GetMapping("/drives/{driveId}/requirements")
    public List<DriveSkillRequirementDto> getDriveRequirements(@PathVariable Long driveId) {
        return placementGapService.getDriveRequirements(driveId);
    }

    @PostMapping("/drives/{driveId}/requirements")
    public ResponseEntity<DriveSkillRequirementDto> addDriveRequirement(
            @PathVariable Long driveId,
            @Valid @RequestBody DriveSkillRequirementDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(placementGapService.addDriveRequirement(driveId, dto, authentication));
    }

    @PutMapping("/requirements/{requirementId}")
    public ResponseEntity<DriveSkillRequirementDto> updateDriveRequirement(
            @PathVariable Long requirementId,
            @Valid @RequestBody DriveSkillRequirementDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(
                placementGapService.updateDriveRequirement(requirementId, dto, authentication));
    }

    @DeleteMapping("/requirements/{requirementId}")
    public ResponseEntity<Void> deleteDriveRequirement(@PathVariable Long requirementId) {
        placementGapService.deleteDriveRequirement(requirementId);
        return ResponseEntity.noContent().build();
    }

    // ---- Gap Analysis & Personalized Resource Matching ----

    @GetMapping("/analyze/{driveId}")
    public ResponseEntity<PlacementGapAnalysisDto> analyzeDriveGap(
            @PathVariable Long driveId,
            Authentication authentication) {
        return ResponseEntity.ok(placementGapService.analyzeDriveGap(driveId, authentication));
    }

    // ---- Learning Resource Catalogue ----

    @GetMapping("/resources")
    public List<LearningResourceDto> getLearningResources(
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(required = false) SkillCategory category,
            Authentication authentication) {
        return placementGapService.getLearningResources(includeInactive, category, authentication);
    }

    @PostMapping("/resources")
    public ResponseEntity<LearningResourceDto> createLearningResource(
            @Valid @RequestBody LearningResourceDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(placementGapService.createLearningResource(dto, authentication));
    }

    @PutMapping("/resources/{id}")
    public ResponseEntity<LearningResourceDto> updateLearningResource(
            @PathVariable Long id,
            @Valid @RequestBody LearningResourceDto dto) {
        return ResponseEntity.ok(placementGapService.updateLearningResource(id, dto));
    }

    @PatchMapping("/resources/{id}/active")
    public ResponseEntity<LearningResourceDto> setLearningResourceActive(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ResponseEntity.ok(placementGapService.setLearningResourceActive(id, active));
    }

    // ---- Student Learning Progress ----

    @GetMapping("/progress/me")
    public List<StudentResourceProgressDto> getMyProgress(Authentication authentication) {
        return placementGapService.getMyProgress(authentication);
    }

    @PutMapping("/progress/{resourceId}")
    public ResponseEntity<StudentResourceProgressDto> updateMyProgress(
            @PathVariable Long resourceId,
            @Valid @RequestBody LearningProgressUpdateDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(placementGapService.updateMyProgress(resourceId, dto, authentication));
    }
}
