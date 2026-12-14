package com.smartcampus.controller;

import com.smartcampus.dto.ChallengeDashboardDto;
import com.smartcampus.dto.ChallengeDetailStudentDto;
import com.smartcampus.dto.ChallengeQuestionAdminDto;
import com.smartcampus.dto.ChallengeSubmissionDto;
import com.smartcampus.dto.ChallengeSubmissionResultDto;
import com.smartcampus.dto.ChallengeTopicGroupDto;
import com.smartcampus.dto.LeaderboardEntryDto;
import com.smartcampus.dto.PersonalizedChallengeDto;
import com.smartcampus.dto.SkillChallengeSummaryDto;
import com.smartcampus.entity.ChallengeType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.entity.TargetJobRole;
import com.smartcampus.service.ChallengeService;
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
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final ChallengeService challengeService;

    public ChallengeController(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    // ---- Shared Browse & Leaderboard ----

    @GetMapping
    public List<SkillChallengeSummaryDto> getChallenges(
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(required = false) SkillCategory category,
            @RequestParam(required = false) SkillLevelLabel difficulty,
            @RequestParam(required = false) ChallengeType type,
            @RequestParam(required = false) String topic,
            Authentication authentication) {
        return challengeService.getChallenges(
                includeInactive, category, difficulty, type, topic, authentication);
    }

    @GetMapping("/topics")
    public List<ChallengeTopicGroupDto> getTopics(Authentication authentication) {
        return challengeService.getTopics(authentication);
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntryDto> getLeaderboard() {
        return challengeService.getLeaderboard();
    }

    @GetMapping("/dashboard/me")
    public ResponseEntity<ChallengeDashboardDto> getMyDashboard(Authentication authentication) {
        return ResponseEntity.ok(challengeService.getMyDashboard(authentication));
    }

    @GetMapping("/attempts/{attemptId}")
    public ResponseEntity<ChallengeSubmissionResultDto> getMyAttemptDetail(
            @PathVariable Long attemptId,
            Authentication authentication) {
        return ResponseEntity.ok(challengeService.getMyAttemptDetail(attemptId, authentication));
    }

    @GetMapping("/personalized")
    public List<PersonalizedChallengeDto> getPersonalizedChallenges(
            @RequestParam(required = false) TargetJobRole targetRole,
            @RequestParam(required = false) Long driveId,
            Authentication authentication) {
        return challengeService.getPersonalizedChallenges(targetRole, driveId, authentication);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChallengeDetailStudentDto> getChallengeForPlay(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(challengeService.getChallengeForPlay(id, authentication));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<ChallengeSubmissionResultDto> submitChallenge(
            @PathVariable Long id,
            @Valid @RequestBody ChallengeSubmissionDto submission,
            Authentication authentication) {
        return ResponseEntity.ok(challengeService.submitChallenge(id, submission, authentication));
    }

    // ---- Admin & Faculty Challenge + Question Management ----

    @PostMapping
    public ResponseEntity<SkillChallengeSummaryDto> createChallenge(
            @Valid @RequestBody SkillChallengeSummaryDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(challengeService.createChallenge(dto, authentication));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SkillChallengeSummaryDto> updateChallenge(
            @PathVariable Long id,
            @Valid @RequestBody SkillChallengeSummaryDto dto) {
        return ResponseEntity.ok(challengeService.updateChallenge(id, dto));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<SkillChallengeSummaryDto> setChallengeActive(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ResponseEntity.ok(challengeService.setChallengeActive(id, active));
    }

    @GetMapping("/{challengeId}/questions")
    public List<ChallengeQuestionAdminDto> getChallengeQuestions(@PathVariable Long challengeId) {
        return challengeService.getChallengeQuestionsForCurator(challengeId);
    }

    @PostMapping("/{challengeId}/questions")
    public ResponseEntity<ChallengeQuestionAdminDto> addQuestion(
            @PathVariable Long challengeId,
            @Valid @RequestBody ChallengeQuestionAdminDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(challengeService.addQuestion(challengeId, dto));
    }

    @PutMapping("/questions/{questionId}")
    public ResponseEntity<ChallengeQuestionAdminDto> updateQuestion(
            @PathVariable Long questionId,
            @Valid @RequestBody ChallengeQuestionAdminDto dto) {
        return ResponseEntity.ok(challengeService.updateQuestion(questionId, dto));
    }

    @DeleteMapping("/questions/{questionId}")
    public ResponseEntity<Void> deleteQuestion(@PathVariable Long questionId) {
        challengeService.deleteQuestion(questionId);
        return ResponseEntity.noContent().build();
    }
}
