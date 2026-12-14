package com.smartcampus.service;

import com.smartcampus.dto.ChallengeAnswerItemDto;
import com.smartcampus.dto.ChallengeAttemptDto;
import com.smartcampus.dto.ChallengeDashboardDto;
import com.smartcampus.dto.ChallengeDetailStudentDto;
import com.smartcampus.dto.ChallengeQuestionAdminDto;
import com.smartcampus.dto.ChallengeQuestionFeedbackDto;
import com.smartcampus.dto.ChallengeQuestionStudentDto;
import com.smartcampus.dto.ChallengeSubmissionDto;
import com.smartcampus.dto.ChallengeSubmissionResultDto;
import com.smartcampus.dto.ChallengeTopicGroupDto;
import com.smartcampus.dto.LeaderboardEntryDto;
import com.smartcampus.dto.PersonalizedChallengeDto;
import com.smartcampus.dto.PlacementGapAnalysisDto;
import com.smartcampus.dto.RoleSkillBreakdownDto;
import com.smartcampus.dto.SkillChallengeSummaryDto;
import com.smartcampus.dto.SkillGapItemDto;
import com.smartcampus.dto.StudentBadgeDto;
import com.smartcampus.dto.TopicPerformanceDto;
import com.smartcampus.entity.ChallengeAttempt;
import com.smartcampus.entity.ChallengeAttemptAnswer;
import com.smartcampus.entity.ChallengeQuestion;
import com.smartcampus.entity.ChallengeType;
import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.RoleGapAssessment;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillChallenge;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentBadge;
import com.smartcampus.entity.StudentSkillAssessment;
import com.smartcampus.entity.TargetJobRole;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.ChallengeAttemptAnswerRepository;
import com.smartcampus.repository.ChallengeAttemptRepository;
import com.smartcampus.repository.ChallengeQuestionRepository;
import com.smartcampus.repository.RoleGapAssessmentRepository;
import com.smartcampus.repository.SkillChallengeRepository;
import com.smartcampus.repository.StudentBadgeRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSkillAssessmentRepository;
import com.smartcampus.repository.UserRepository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ChallengeService {

    private static final double PASS_ACCURACY_THRESHOLD = 60.0;

    private final SkillChallengeRepository challengeRepository;
    private final ChallengeQuestionRepository questionRepository;
    private final ChallengeAttemptRepository attemptRepository;
    private final ChallengeAttemptAnswerRepository attemptAnswerRepository;
    private final StudentBadgeRepository badgeRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final StudentSkillAssessmentRepository skillAssessmentRepository;
    private final RoleGapAssessmentRepository roleGapAssessmentRepository;
    private final PlacementGapService placementGapService;
    private final ObjectMapper objectMapper;

    public ChallengeService(
            SkillChallengeRepository challengeRepository,
            ChallengeQuestionRepository questionRepository,
            ChallengeAttemptRepository attemptRepository,
            ChallengeAttemptAnswerRepository attemptAnswerRepository,
            StudentBadgeRepository badgeRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            StudentSkillAssessmentRepository skillAssessmentRepository,
            RoleGapAssessmentRepository roleGapAssessmentRepository,
            PlacementGapService placementGapService,
            ObjectMapper objectMapper) {
        this.challengeRepository = challengeRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.badgeRepository = badgeRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.skillAssessmentRepository = skillAssessmentRepository;
        this.roleGapAssessmentRepository = roleGapAssessmentRepository;
        this.placementGapService = placementGapService;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    // ---- Topics Organization ----

    public List<ChallengeTopicGroupDto> getTopics(Authentication authentication) {
        List<SkillChallenge> activeChallenges =
                challengeRepository.findByActiveTrueOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc();

        Map<String, List<SkillChallenge>> byTopic = new LinkedHashMap<>();
        for (SkillChallenge c : activeChallenges) {
            String key = c.getSkillTopic() != null ? c.getSkillTopic().trim() : "General";
            byTopic.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
        }

        List<ChallengeAttempt> studentAttempts = List.of();
        if (hasRole(authentication, "ROLE_STUDENT")) {
            studentAttempts = tryResolveStudent(authentication)
                    .map(s -> attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(s.getId()))
                    .orElse(List.of());
        }

        Map<String, List<ChallengeAttempt>> attemptsByTopic = studentAttempts.stream()
                .collect(Collectors.groupingBy(a -> a.getChallenge().getSkillTopic().trim().toLowerCase()));

        return byTopic.entrySet().stream()
                .map(entry -> {
                    String topicName = entry.getKey();
                    List<SkillChallenge> items = entry.getValue();
                    List<SkillChallengeSummaryDto> summaries = items.stream()
                            .map(this::toSummaryDto)
                            .toList();

                    long totalQuestions = summaries.stream().mapToLong(SkillChallengeSummaryDto::getQuestionCount).sum();
                    int totalXp = items.stream().mapToInt(SkillChallenge::getXpReward).sum();

                    List<ChallengeAttempt> topicAttempts = attemptsByTopic.getOrDefault(
                            topicName.toLowerCase(), List.of());
                    double avgAcc = topicAttempts.isEmpty()
                            ? 0.0
                            : roundTwo(topicAttempts.stream()
                                    .mapToDouble(ChallengeAttempt::getAccuracyPercentage)
                                    .average()
                                    .orElse(0.0));
                    int xpEarned = topicAttempts.stream().mapToInt(ChallengeAttempt::getXpAwarded).sum();

                    ChallengeTopicGroupDto group = new ChallengeTopicGroupDto();
                    group.setTopic(topicName);
                    group.setSkillCategory(items.get(0).getSkillCategory());
                    group.setChallengeCount(items.size());
                    group.setQuestionCount(totalQuestions);
                    group.setTotalXpAvailable(totalXp);
                    group.setAttemptsCount(topicAttempts.size());
                    group.setAverageAccuracy(avgAcc);
                    group.setBestXpEarned(xpEarned);
                    group.setChallenges(summaries);
                    return group;
                })
                .sorted(Comparator.comparing(ChallengeTopicGroupDto::getTopic, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    // ---- Browse & Play Challenges ----

    public List<SkillChallengeSummaryDto> getChallenges(
            boolean includeInactive,
            SkillCategory categoryFilter,
            SkillLevelLabel difficultyFilter,
            ChallengeType typeFilter,
            String topicFilter,
            Authentication authentication) {
        boolean canSeeInactive = includeInactive
                && (hasRole(authentication, "ROLE_ADMIN") || hasRole(authentication, "ROLE_FACULTY"));

        List<SkillChallenge> list = canSeeInactive
                ? challengeRepository.findAllByOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc()
                : challengeRepository.findByActiveTrueOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc();

        String normalizedTopic = normalizeOptional(topicFilter);
        return list.stream()
                .filter(c -> categoryFilter == null || c.getSkillCategory() == categoryFilter)
                .filter(c -> difficultyFilter == null || c.getDifficulty() == difficultyFilter)
                .filter(c -> typeFilter == null || c.getChallengeType() == typeFilter)
                .filter(c -> normalizedTopic == null
                        || c.getSkillTopic().toLowerCase().contains(normalizedTopic.toLowerCase()))
                .map(this::toSummaryDto)
                .toList();
    }

    public ChallengeDetailStudentDto getChallengeForPlay(Long challengeId, Authentication authentication) {
        validateId(challengeId, "Challenge id");
        SkillChallenge challenge = challengeRepository.findById(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found with id: " + challengeId));

        if (!challenge.isActive()
                && !hasRole(authentication, "ROLE_ADMIN")
                && !hasRole(authentication, "ROLE_FACULTY")) {
            throw new BadRequestException("This challenge is currently inactive");
        }

        List<ChallengeQuestionStudentDto> questions = questionRepository
                .findByChallengeIdOrderByQuestionOrderAscIdAsc(challengeId)
                .stream()
                .map(this::toStudentQuestionDto)
                .toList();

        ChallengeDetailStudentDto detail = new ChallengeDetailStudentDto();
        detail.setChallenge(toSummaryDto(challenge));
        detail.setQuestions(questions);
        return detail;
    }

    @Transactional
    public ChallengeSubmissionResultDto submitChallenge(
            Long challengeId,
            ChallengeSubmissionDto submission,
            Authentication authentication) {
        validateId(challengeId, "Challenge id");
        Student student = resolveAuthenticatedStudent(authentication);
        SkillChallenge challenge = challengeRepository.findById(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found with id: " + challengeId));

        if (!challenge.isActive()) {
            throw new BadRequestException("Cannot submit attempts for an inactive challenge");
        }

        List<ChallengeQuestion> questions =
                questionRepository.findByChallengeIdOrderByQuestionOrderAscIdAsc(challengeId);
        if (questions.isEmpty()) {
            throw new BadRequestException("This challenge does not have any questions configured yet");
        }

        Map<Long, ChallengeAnswerItemDto> submittedByQuestionId = new HashMap<>();
        if (submission.getAnswers() != null) {
            for (ChallengeAnswerItemDto ans : submission.getAnswers()) {
                submittedByQuestionId.putIfAbsent(ans.getQuestionId(), ans);
            }
        }

        int scoreEarned = 0;
        int maxScore = 0;
        int correctCount = 0;
        List<ChallengeQuestionFeedbackDto> feedbackList = new ArrayList<>();
        List<ChallengeAttemptAnswer> answerEntities = new ArrayList<>();

        for (ChallengeQuestion question : questions) {
            int qPoints = question.getPoints() != null ? question.getPoints() : 10;
            maxScore += qPoints;

            ChallengeAnswerItemDto provided = submittedByQuestionId.get(question.getId());
            boolean isTextMode = question.getExpectedTextAnswer() != null && !question.getExpectedTextAnswer().isBlank();
            boolean correct;
            String submittedDisplay;
            String correctDisplay;

            if (isTextMode) {
                String rawText = provided != null ? provided.getTextAnswer() : null;
                submittedDisplay = rawText != null && !rawText.isBlank() ? rawText.trim() : "(No answer)";
                correctDisplay = question.getExpectedTextAnswer().trim();
                correct = rawText != null
                        && normalizeOutputAnswer(rawText).equalsIgnoreCase(normalizeOutputAnswer(correctDisplay));
            } else {
                String rawOpt = provided != null ? provided.getSelectedOption() : null;
                submittedDisplay = rawOpt != null && !rawOpt.isBlank() ? rawOpt.trim().toUpperCase() : "(No answer)";
                correctDisplay = question.getCorrectOption() != null ? question.getCorrectOption().trim().toUpperCase() : "";
                correct = !correctDisplay.isEmpty() && correctDisplay.equals(submittedDisplay);
            }

            if (correct) {
                scoreEarned += qPoints;
                correctCount++;
            }

            ChallengeQuestionFeedbackDto fb = new ChallengeQuestionFeedbackDto();
            fb.setQuestionId(question.getId());
            fb.setPrompt(question.getPrompt());
            fb.setCorrect(correct);
            fb.setSubmittedAnswer(submittedDisplay);
            fb.setCorrectAnswer(correctDisplay);
            fb.setExplanation(question.getExplanation());
            fb.setPointsEarned(correct ? qPoints : 0);
            fb.setMaxPoints(qPoints);
            feedbackList.add(fb);

            ChallengeAttemptAnswer ansEntity = new ChallengeAttemptAnswer();
            ansEntity.setQuestion(question);
            ansEntity.setSubmittedAnswer(submittedDisplay.length() > 500
                    ? submittedDisplay.substring(0, 500)
                    : submittedDisplay);
            ansEntity.setCorrect(correct);
            ansEntity.setPointsEarned(correct ? qPoints : 0);
            answerEntities.add(ansEntity);
        }

        double accuracy = maxScore == 0 ? 0.0 : roundTwo((scoreEarned * 100.0) / maxScore);
        boolean passed = accuracy >= PASS_ACCURACY_THRESHOLD;

        // Prevent XP farming: max reward per challenge is challenge.getXpReward();
        // repeated identical or lower scores earn 0 XP; genuine improvements earn only the delta.
        int maxChallengeXp = challenge.getXpReward();
        int targetEarnedForAccuracy = correctCount == 0
                ? 0
                : (int) Math.round((accuracy / 100.0) * maxChallengeXp);

        List<ChallengeAttempt> priorAttemptsForChallenge =
                attemptRepository.findByStudentIdAndChallengeIdOrderBySubmittedAtDescIdDesc(student.getId(), challengeId);
        int priorXpOnChallenge = priorAttemptsForChallenge.stream()
                .mapToInt(ChallengeAttempt::getXpAwarded)
                .sum();
        int cappedPrior = Math.min(maxChallengeXp, priorXpOnChallenge);
        int xpAwarded = Math.max(0, Math.min(maxChallengeXp, targetEarnedForAccuracy) - cappedPrior);

        LocalDate today = LocalDate.now();
        ChallengeAttempt attempt = new ChallengeAttempt();
        attempt.setStudent(student);
        attempt.setChallenge(challenge);
        attempt.setSubmittedDate(today);
        attempt.setSubmittedAt(Instant.now());
        attempt.setScoreEarned(scoreEarned);
        attempt.setMaxScore(maxScore);
        attempt.setCorrectCount(correctCount);
        attempt.setTotalQuestions(questions.size());
        attempt.setAccuracyPercentage(accuracy);
        attempt.setXpAwarded(xpAwarded);
        attempt.setTimeTakenSeconds(submission.getTimeTakenSeconds());
        attempt.setPassed(passed);

        ChallengeAttempt savedAttempt = attemptRepository.save(attempt);

        for (ChallengeAttemptAnswer ans : answerEntities) {
            ans.setAttempt(savedAttempt);
        }
        attemptAnswerRepository.saveAll(answerEntities);

        List<StudentBadgeDto> newlyUnlocked = evaluateAndAwardBadges(student, savedAttempt, today);

        ChallengeSubmissionResultDto result = new ChallengeSubmissionResultDto();
        result.setAttemptId(savedAttempt.getId());
        result.setChallengeId(challenge.getId());
        result.setChallengeTitle(challenge.getTitle());
        result.setSubmittedDate(today);
        result.setSubmittedAt(savedAttempt.getSubmittedAt());
        result.setScoreEarned(scoreEarned);
        result.setMaxScore(maxScore);
        result.setCorrectCount(correctCount);
        result.setTotalQuestions(questions.size());
        result.setAccuracyPercentage(accuracy);
        result.setXpAwarded(xpAwarded);
        result.setTotalXpEarnedForChallenge(cappedPrior + xpAwarded);
        result.setMaxChallengeXp(maxChallengeXp);
        result.setPassed(passed);
        result.setXpNote(buildXpNote(xpAwarded, cappedPrior + xpAwarded, maxChallengeXp));
        if (passed) {
            result.setReassessmentSuggestion(
                    "Great progress in " + challenge.getSkillTopic()
                            + "! Challenge scores do not auto-modify your official skill ratings; visit Gap Analyzer & Prep to reassess if you feel ready.");
        }
        result.setNewlyUnlockedBadges(newlyUnlocked);
        result.setFeedback(feedbackList);
        return result;
    }

    // ---- Student Dashboard, Personalized Challenges & Leaderboard ----

    public ChallengeDashboardDto getMyDashboard(Authentication authentication) {
        Student student = resolveAuthenticatedStudent(authentication);
        List<ChallengeAttempt> attempts = attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(student.getId());
        List<StudentBadge> badges = badgeRepository.findByStudentIdOrderByEarnedDateDescIdDesc(student.getId());

        int totalXp = attempts.stream().mapToInt(ChallengeAttempt::getXpAwarded).sum();
        int passedDistinct = (int) attempts.stream()
                .filter(ChallengeAttempt::isPassed)
                .map(a -> a.getChallenge().getId())
                .distinct()
                .count();
        double overallAccuracy = attempts.isEmpty()
                ? 0.0
                : roundTwo(attempts.stream().mapToDouble(ChallengeAttempt::getAccuracyPercentage).average().orElse(0.0));

        SkillLevelLabel suggestedDifficulty = suggestDifficultyFromAccuracy(attempts.isEmpty() ? null : overallAccuracy);

        List<TopicPerformanceDto> topicPerformances = buildTopicPerformances(attempts);
        List<String> strengths = topicPerformances.stream()
                .filter(t -> t.getAverageAccuracy() >= 80.0)
                .map(t -> t.getSkillTopic() + " (" + t.getAverageAccuracy() + "%)")
                .toList();
        List<String> weakTopics = topicPerformances.stream()
                .filter(t -> t.getAverageAccuracy() < 60.0)
                .map(t -> t.getSkillTopic() + " (" + t.getAverageAccuracy() + "%)")
                .toList();

        SkillChallenge daily = challengeRepository
                .findByActiveTrueOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc()
                .stream()
                .filter(SkillChallenge::isDailyChallenge)
                .findFirst()
                .orElse(null);

        ChallengeDashboardDto dto = new ChallengeDashboardDto();
        dto.setStudentId(student.getId());
        dto.setStudentName(student.getName());
        dto.setStudentRollNumber(student.getRollNumber());
        dto.setTotalXp(totalXp);
        dto.setTotalAttempts(attempts.size());
        dto.setPassedChallengesCount(passedDistinct);
        dto.setOverallAccuracy(overallAccuracy);
        dto.setSuggestedDifficulty(suggestedDifficulty);
        dto.setDailyChallenge(daily != null ? toSummaryDto(daily) : null);
        dto.setBadges(badges.stream().map(this::toBadgeDto).toList());
        dto.setTopicPerformances(topicPerformances);
        dto.setStrengths(strengths);
        dto.setWeakTopics(weakTopics);
        dto.setRecentAttempts(attempts.stream().map(this::toAttemptDto).toList());
        return dto;
    }

    public ChallengeSubmissionResultDto getMyAttemptDetail(Long attemptId, Authentication authentication) {
        validateId(attemptId, "Attempt id");
        Student student = resolveAuthenticatedStudent(authentication);
        ChallengeAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge attempt not found with id: " + attemptId));

        if (!attempt.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("Students can view only their own challenge attempts");
        }

        List<ChallengeAttemptAnswer> savedAnswers = attemptAnswerRepository.findByAttemptIdOrderByIdAsc(attemptId);
        List<ChallengeQuestionFeedbackDto> feedback = savedAnswers.stream()
                .map(ans -> {
                    ChallengeQuestion q = ans.getQuestion();
                    boolean isText = q.getExpectedTextAnswer() != null && !q.getExpectedTextAnswer().isBlank();
                    String correctAnswer = isText
                            ? q.getExpectedTextAnswer().trim()
                            : (q.getCorrectOption() != null ? q.getCorrectOption().trim().toUpperCase() : "");

                    ChallengeQuestionFeedbackDto fb = new ChallengeQuestionFeedbackDto();
                    fb.setQuestionId(q.getId());
                    fb.setPrompt(q.getPrompt());
                    fb.setCorrect(ans.isCorrect());
                    fb.setSubmittedAnswer(ans.getSubmittedAnswer());
                    fb.setCorrectAnswer(correctAnswer);
                    fb.setExplanation(q.getExplanation());
                    fb.setPointsEarned(ans.getPointsEarned());
                    fb.setMaxPoints(q.getPoints() != null ? q.getPoints() : 10);
                    return fb;
                })
                .toList();

        SkillChallenge challenge = attempt.getChallenge();
        ChallengeSubmissionResultDto result = new ChallengeSubmissionResultDto();
        result.setAttemptId(attempt.getId());
        result.setChallengeId(challenge.getId());
        result.setChallengeTitle(challenge.getTitle());
        result.setSubmittedDate(attempt.getSubmittedDate());
        result.setSubmittedAt(attempt.getSubmittedAt());
        result.setScoreEarned(attempt.getScoreEarned());
        result.setMaxScore(attempt.getMaxScore());
        result.setCorrectCount(attempt.getCorrectCount());
        result.setTotalQuestions(attempt.getTotalQuestions());
        result.setAccuracyPercentage(attempt.getAccuracyPercentage());
        result.setXpAwarded(attempt.getXpAwarded());
        result.setTotalXpEarnedForChallenge(attempt.getXpAwarded());
        result.setMaxChallengeXp(challenge.getXpReward());
        result.setPassed(attempt.isPassed());
        result.setXpNote("Attempt recorded on " + attempt.getSubmittedDate() + " (+" + attempt.getXpAwarded() + " XP earned).");
        result.setNewlyUnlockedBadges(List.of());
        result.setFeedback(feedback);
        return result;
    }

    public List<PersonalizedChallengeDto> getPersonalizedChallenges(Long driveId, Authentication authentication) {
        return getPersonalizedChallenges(null, driveId, authentication);
    }

    public List<PersonalizedChallengeDto> getPersonalizedChallenges(
            TargetJobRole targetRole,
            Long driveId,
            Authentication authentication) {
        Student student = resolveAuthenticatedStudent(authentication);
        List<SkillChallenge> activeChallenges =
                challengeRepository.findByActiveTrueOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc();
        List<ChallengeAttempt> attempts = attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(student.getId());
        List<StudentSkillAssessment> skillAssessments =
                skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(student.getId());

        double avgAccuracy = attempts.stream()
                .mapToDouble(ChallengeAttempt::getAccuracyPercentage)
                .average()
                .orElse(-1.0);
        SkillLevelLabel suggestedDifficulty = suggestDifficultyFromAccuracy(avgAccuracy >= 0 ? avgAccuracy : null);

        Set<Long> passedChallengeIds = attempts.stream()
                .filter(ChallengeAttempt::isPassed)
                .map(a -> a.getChallenge().getId())
                .collect(Collectors.toSet());

        Map<SkillCategory, Double> attemptAccuracyByCategory = attempts.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getChallenge().getSkillCategory(),
                        Collectors.averagingDouble(ChallengeAttempt::getAccuracyPercentage)));

        List<RoleSkillBreakdownDto> roleGaps = resolveRoleGapsForPersonalization(student.getId(), targetRole);

        List<SkillGapItemDto> driveGaps = List.of();
        if (driveId != null && roleGaps.isEmpty()) {
            PlacementGapAnalysisDto gapAnalysis = placementGapService.analyzeDriveGap(driveId, authentication);
            if (gapAnalysis.isRequirementsAvailable() && gapAnalysis.getSkillGaps() != null) {
                driveGaps = gapAnalysis.getSkillGaps().stream()
                        .filter(g -> !g.isMet())
                        .toList();
            }
        }

        List<PersonalizedChallengeDto> ranked = new ArrayList<>();
        for (SkillChallenge challenge : activeChallenges) {
            int priority = 0;
            List<String> reasons = new ArrayList<>();

            // 1. Role Gap Analyzer identified gaps
            for (RoleSkillBreakdownDto roleGap : roleGaps) {
                if (topicsMatch(challenge.getSkillTopic(), roleGap.getSkillName())) {
                    int bonus = roleGap.getSeverity() == GapSeverity.HIGH ? 60
                            : (roleGap.getSeverity() == GapSeverity.MEDIUM ? 45 : 30);
                    priority += bonus;
                    reasons.add(roleGap.getSeverity() + " gap in " + roleGap.getSkillName()
                            + " (level " + roleGap.getCurrentLevel() + "/" + roleGap.getExpectedLevel() + ")");
                    break;
                } else if (challenge.getSkillCategory() == roleGap.getSkillCategory()) {
                    priority += 25;
                    reasons.add("Supports role gap category: " + roleGap.getSkillCategory());
                    break;
                }
            }

            // Legacy optional drive gap support
            for (SkillGapItemDto gap : driveGaps) {
                if (topicsMatch(challenge.getSkillTopic(), gap.getSkillName())) {
                    int bonus = gap.getSeverity() == GapSeverity.HIGH ? 60
                            : (gap.getSeverity() == GapSeverity.MEDIUM ? 45 : 30);
                    priority += bonus;
                    reasons.add(gap.getSeverity() + " skill gap in " + gap.getSkillName() + " for selected placement drive");
                    break;
                } else if (challenge.getSkillCategory() == gap.getSkillCategory()) {
                    priority += 25;
                    reasons.add("Matches gapped drive category: " + gap.getSkillCategory());
                    break;
                }
            }

            // 2. Weak self-assessed skills (<= 2/5)
            for (StudentSkillAssessment assessment : skillAssessments) {
                if (assessment.getProficiencyLevel() <= 2
                        && topicsMatch(challenge.getSkillTopic(), assessment.getSkillName())) {
                    priority += 25;
                    reasons.add("Targets low assessed skill (" + assessment.getSkillName() + ": "
                            + assessment.getProficiencyLevel() + "/5)");
                    break;
                }
            }

            // 3. Low challenge attempt accuracy in category
            Double catAcc = attemptAccuracyByCategory.get(challenge.getSkillCategory());
            if (catAcc != null && catAcc < PASS_ACCURACY_THRESHOLD) {
                priority += 20;
                reasons.add("Reinforces weak quiz/practice area (" + roundTwo(catAcc) + "% accuracy)");
            }

            // 4. Difficulty alignment & unpassed bonus
            if (challenge.getDifficulty() == suggestedDifficulty) {
                priority += 15;
            }
            if (!passedChallengeIds.contains(challenge.getId())) {
                priority += 10;
            }
            if (challenge.isDailyChallenge()) {
                priority += 5;
            }

            if (reasons.isEmpty()) {
                reasons.add("Recommended " + challenge.getDifficulty() + " practice aligned with your "
                        + suggestedDifficulty + " performance tier");
            }

            PersonalizedChallengeDto item = new PersonalizedChallengeDto();
            item.setChallenge(toSummaryDto(challenge));
            item.setSuggestedDifficulty(suggestedDifficulty);
            item.setRecommendationReason(String.join("; ", reasons));
            item.setPriorityScore(priority);
            ranked.add(item);
        }

        ranked.sort(Comparator.comparingInt(PersonalizedChallengeDto::getPriorityScore).reversed()
                .thenComparing(c -> c.getChallenge().getTitle()));
        return ranked;
    }

    public List<LeaderboardEntryDto> getLeaderboard() {
        List<ChallengeAttempt> allAttempts = attemptRepository.findAllByOrderBySubmittedAtDescIdDesc();
        List<StudentBadge> allBadges = badgeRepository.findAllByOrderByIdDesc();

        Map<Long, Integer> xpByStudent = new HashMap<>();
        Map<Long, Set<Long>> passedByStudent = new HashMap<>();
        Map<Long, Student> studentMap = new HashMap<>();

        for (ChallengeAttempt attempt : allAttempts) {
            Student s = attempt.getStudent();
            studentMap.putIfAbsent(s.getId(), s);
            xpByStudent.merge(s.getId(), attempt.getXpAwarded(), Integer::sum);
            if (attempt.isPassed()) {
                passedByStudent.computeIfAbsent(s.getId(), k -> new HashSet<>())
                        .add(attempt.getChallenge().getId());
            }
        }

        Map<Long, Integer> badgesByStudent = new HashMap<>();
        for (StudentBadge badge : allBadges) {
            badgesByStudent.merge(badge.getStudent().getId(), 1, Integer::sum);
        }

        List<LeaderboardEntryDto> entries = studentMap.values().stream()
                .map(s -> {
                    LeaderboardEntryDto entry = new LeaderboardEntryDto();
                    entry.setDisplayName(maskStudentNameForLeaderboard(s));
                    entry.setTotalXp(xpByStudent.getOrDefault(s.getId(), 0));
                    entry.setChallengesPassed(passedByStudent.getOrDefault(s.getId(), Set.of()).size());
                    entry.setBadgeCount(badgesByStudent.getOrDefault(s.getId(), 0));
                    return entry;
                })
                .sorted(Comparator.comparingInt(LeaderboardEntryDto::getTotalXp).reversed()
                        .thenComparing(Comparator.comparingInt(LeaderboardEntryDto::getChallengesPassed).reversed())
                        .thenComparing(LeaderboardEntryDto::getDisplayName))
                .limit(20)
                .collect(Collectors.toList());

        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).setRank(i + 1);
        }
        return entries;
    }

    // ---- Admin & Faculty Challenge + Question Management ----

    @Transactional
    public SkillChallengeSummaryDto createChallenge(SkillChallengeSummaryDto dto, Authentication authentication) {
        String title = normalizeRequired(dto.getTitle());
        if (challengeRepository.findByTitleIgnoreCase(title).isPresent()) {
            throw new ConflictException("A challenge with title '" + title + "' already exists");
        }

        if (dto.isDailyChallenge()) {
            clearExistingDailyFlag();
        }

        SkillChallenge entity = new SkillChallenge();
        applyChallengeFields(dto, entity, title);
        entity.setCreatedBy(authentication != null ? authentication.getName() : "admin");
        entity.setCreatedDate(LocalDate.now());
        return toSummaryDto(challengeRepository.save(entity));
    }

    @Transactional
    public SkillChallengeSummaryDto updateChallenge(Long id, SkillChallengeSummaryDto dto) {
        validateId(id, "Challenge id");
        SkillChallenge existing = challengeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found with id: " + id));

        String title = normalizeRequired(dto.getTitle());
        challengeRepository.findByTitleIgnoreCase(title)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("A challenge with title '" + title + "' already exists");
                });

        if (dto.isDailyChallenge() && !existing.isDailyChallenge()) {
            clearExistingDailyFlag();
        }

        applyChallengeFields(dto, existing, title);
        return toSummaryDto(challengeRepository.save(existing));
    }

    @Transactional
    public SkillChallengeSummaryDto setChallengeActive(Long id, boolean active) {
        validateId(id, "Challenge id");
        SkillChallenge existing = challengeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found with id: " + id));
        existing.setActive(active);
        return toSummaryDto(challengeRepository.save(existing));
    }

    public List<ChallengeQuestionAdminDto> getChallengeQuestionsForCurator(Long challengeId) {
        validateId(challengeId, "Challenge id");
        if (!challengeRepository.existsById(challengeId)) {
            throw new ResourceNotFoundException("Challenge not found with id: " + challengeId);
        }
        return questionRepository.findByChallengeIdOrderByQuestionOrderAscIdAsc(challengeId)
                .stream()
                .map(this::toAdminQuestionDto)
                .toList();
    }

    @Transactional
    public ChallengeQuestionAdminDto addQuestion(Long challengeId, ChallengeQuestionAdminDto dto) {
        validateId(challengeId, "Challenge id");
        SkillChallenge challenge = challengeRepository.findById(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found with id: " + challengeId));

        validateQuestionAnswerConfig(dto);

        ChallengeQuestion entity = new ChallengeQuestion();
        entity.setChallenge(challenge);
        long existingCount = questionRepository.countByChallengeId(challengeId);
        entity.setQuestionOrder(dto.getQuestionOrder() != null ? dto.getQuestionOrder() : (int) existingCount + 1);
        applyQuestionFields(dto, entity);

        return toAdminQuestionDto(questionRepository.save(entity));
    }

    @Transactional
    public ChallengeQuestionAdminDto updateQuestion(Long questionId, ChallengeQuestionAdminDto dto) {
        validateId(questionId, "Question id");
        ChallengeQuestion existing = questionRepository.findWithChallengeById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + questionId));

        validateQuestionAnswerConfig(dto);
        if (dto.getQuestionOrder() != null) {
            existing.setQuestionOrder(dto.getQuestionOrder());
        }
        applyQuestionFields(dto, existing);

        return toAdminQuestionDto(questionRepository.save(existing));
    }

    @Transactional
    public void deleteQuestion(Long questionId) {
        validateId(questionId, "Question id");
        if (!questionRepository.existsById(questionId)) {
            throw new ResourceNotFoundException("Question not found with id: " + questionId);
        }
        questionRepository.deleteById(questionId);
    }

    // ---- Internal Helpers ----

    private List<StudentBadgeDto> evaluateAndAwardBadges(
            Student student,
            ChallengeAttempt latestAttempt,
            LocalDate today) {
        List<StudentBadgeDto> newlyUnlocked = new ArrayList<>();
        List<ChallengeAttempt> allStudentAttempts =
                attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(student.getId());

        int totalXp = allStudentAttempts.stream().mapToInt(ChallengeAttempt::getXpAwarded).sum();
        long distinctPassedCategories = allStudentAttempts.stream()
                .filter(ChallengeAttempt::isPassed)
                .map(a -> a.getChallenge().getSkillCategory())
                .distinct()
                .count();

        unlockIfNew(student, newlyUnlocked, "FIRST_STEP", "First Challenge Completed",
                "Completed your first gamified skill challenge.", today);

        if (latestAttempt.getAccuracyPercentage() >= 100.0) {
            unlockIfNew(student, newlyUnlocked, "PRECISION_MASTER", "100% Accuracy",
                    "Achieved 100% accuracy on a challenge attempt.", today);
        }
        if (totalXp >= 100) {
            unlockIfNew(student, newlyUnlocked, "CENTURY_XP", "100 XP Milestone",
                    "Earned 100 cumulative XP through verified challenge performance.", today);
        }
        if (distinctPassedCategories >= 3) {
            unlockIfNew(student, newlyUnlocked, "MULTI_DOMAIN_EXPLORER", "Multi-Domain Explorer",
                    "Passed challenges across 3 or more distinct skill domains.", today);
        }
        if (latestAttempt.getChallenge().isDailyChallenge() && latestAttempt.isPassed()) {
            unlockIfNew(student, newlyUnlocked, "DAILY_CHAMPION", "Daily Challenge Winner",
                    "Passed a designated Daily Challenge.", today);
        }
        return newlyUnlocked;
    }

    private void unlockIfNew(
            Student student,
            List<StudentBadgeDto> newlyUnlocked,
            String code,
            String name,
            String desc,
            LocalDate date) {
        if (!badgeRepository.existsByStudentIdAndBadgeCode(student.getId(), code)) {
            StudentBadge badge = new StudentBadge();
            badge.setStudent(student);
            badge.setBadgeCode(code);
            badge.setBadgeName(name);
            badge.setDescription(desc);
            badge.setEarnedDate(date);
            StudentBadge saved = badgeRepository.save(badge);
            newlyUnlocked.add(toBadgeDto(saved));
        }
    }

    private List<TopicPerformanceDto> buildTopicPerformances(List<ChallengeAttempt> attempts) {
        Map<String, List<ChallengeAttempt>> byTopicKey = attempts.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getChallenge().getSkillCategory().name() + "::" + a.getChallenge().getSkillTopic()));

        return byTopicKey.values().stream()
                .map(group -> {
                    ChallengeAttempt sample = group.get(0);
                    double avg = roundTwo(group.stream()
                            .mapToDouble(ChallengeAttempt::getAccuracyPercentage)
                            .average()
                            .orElse(0.0));
                    TopicPerformanceDto tp = new TopicPerformanceDto();
                    tp.setSkillCategory(sample.getChallenge().getSkillCategory());
                    tp.setSkillTopic(sample.getChallenge().getSkillTopic());
                    tp.setAttempts(group.size());
                    tp.setAverageAccuracy(avg);
                    tp.setStanding(avg >= 80.0 ? "Strength" : (avg >= 60.0 ? "Developing" : "Needs Practice"));
                    return tp;
                })
                .sorted(Comparator.comparingDouble(TopicPerformanceDto::getAverageAccuracy).reversed())
                .toList();
    }

    private SkillLevelLabel suggestDifficultyFromAccuracy(Double avgAccuracy) {
        if (avgAccuracy == null || avgAccuracy < 60.0) {
            return SkillLevelLabel.BEGINNER;
        }
        if (avgAccuracy < 85.0) {
            return SkillLevelLabel.INTERMEDIATE;
        }
        return SkillLevelLabel.ADVANCED;
    }

    private void validateQuestionAnswerConfig(ChallengeQuestionAdminDto dto) {
        String textAnswer = normalizeOptional(dto.getExpectedTextAnswer());
        String correctOpt = normalizeOptional(dto.getCorrectOption());
        if (textAnswer == null && correctOpt == null) {
            throw new BadRequestException(
                    "Question must define either an MCQ correctOption (A-D) or an expectedTextAnswer");
        }
        if (correctOpt != null && (normalizeOptional(dto.getOptionA()) == null
                || normalizeOptional(dto.getOptionB()) == null)) {
            throw new BadRequestException("MCQ questions require at least Option A and Option B");
        }
    }

    private void clearExistingDailyFlag() {
        List<SkillChallenge> all = challengeRepository.findAll();
        for (SkillChallenge sc : all) {
            if (sc.isDailyChallenge()) {
                sc.setDailyChallenge(false);
                challengeRepository.save(sc);
            }
        }
    }

    private void applyChallengeFields(SkillChallengeSummaryDto dto, SkillChallenge target, String title) {
        target.setTitle(title);
        target.setDescription(normalizeRequired(dto.getDescription()));
        target.setChallengeType(dto.getChallengeType());
        target.setSkillCategory(dto.getSkillCategory());
        target.setSkillTopic(normalizeRequired(dto.getSkillTopic()));
        target.setDifficulty(dto.getDifficulty());
        target.setXpReward(dto.getXpReward());
        target.setTimeLimitMinutes(dto.getTimeLimitMinutes());
        target.setDailyChallenge(dto.isDailyChallenge());
        target.setActive(dto.isActive());
    }

    private void applyQuestionFields(ChallengeQuestionAdminDto dto, ChallengeQuestion target) {
        target.setPrompt(normalizeRequired(dto.getPrompt()));
        target.setCodeSnippet(normalizeOptional(dto.getCodeSnippet()));
        target.setSampleInput(normalizeOptional(dto.getSampleInput()));
        target.setExpectedOutputHint(normalizeOptional(dto.getExpectedOutputHint()));
        target.setOptionA(normalizeOptional(dto.getOptionA()));
        target.setOptionB(normalizeOptional(dto.getOptionB()));
        target.setOptionC(normalizeOptional(dto.getOptionC()));
        target.setOptionD(normalizeOptional(dto.getOptionD()));
        String opt = normalizeOptional(dto.getCorrectOption());
        target.setCorrectOption(opt != null ? opt.toUpperCase() : null);
        target.setExpectedTextAnswer(normalizeOptional(dto.getExpectedTextAnswer()));
        target.setExplanation(normalizeRequired(dto.getExplanation()));
        target.setPoints(dto.getPoints());
    }

    private String normalizeOutputAnswer(String raw) {
        return raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
    }

    private String maskStudentNameForLeaderboard(Student student) {
        String name = student.getName() != null ? student.getName().trim() : "Student";
        String[] parts = name.split("\\s+");
        String first = parts[0];
        String initial = parts.length > 1 ? " " + parts[parts.length - 1].charAt(0) + "." : "";
        String roll = student.getRollNumber() != null ? student.getRollNumber() : "";
        return roll.isEmpty() ? (first + initial) : (first + initial + " (" + roll + ")");
    }

    private String buildXpNote(int xpAwarded, int totalEarned, int maxChallengeXp) {
        if (xpAwarded > 0) {
            return String.format("Earned +%d XP! (Challenge total: %d / %d XP)",
                    xpAwarded, totalEarned, maxChallengeXp);
        }
        return String.format(
                "0 additional XP awarded (repeated or non-improved attempt; challenge XP cap: %d / %d).",
                totalEarned, maxChallengeXp);
    }

    private boolean topicsMatch(String topicA, String topicB) {
        if (topicA == null || topicB == null) {
            return false;
        }
        String a = topicA.trim().toLowerCase();
        String b = topicB.trim().toLowerCase();
        if (a.equals(b)) {
            return true;
        }
        if (a.length() >= 3 && b.contains(a)) {
            return true;
        }
        return b.length() >= 3 && a.contains(b);
    }

    private Student resolveAuthenticatedStudent(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + authentication.getName()));

        return studentRepository.findByUserId(user.getId())
                .or(() -> studentRepository.findByEmailIgnoreCase(user.getEmail()))
                .or(() -> studentRepository.findByRollNumberIgnoreCase(user.getUsername()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No student profile is linked to account '" + user.getEmail() + "'"));
    }

    private void validateId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new BadRequestException(label + " must be a positive number");
        }
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private double roundTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String normalizeRequired(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SkillChallengeSummaryDto toSummaryDto(SkillChallenge c) {
        SkillChallengeSummaryDto dto = new SkillChallengeSummaryDto();
        dto.setId(c.getId());
        dto.setTitle(c.getTitle());
        dto.setDescription(c.getDescription());
        dto.setChallengeType(c.getChallengeType());
        dto.setSkillCategory(c.getSkillCategory());
        dto.setSkillTopic(c.getSkillTopic());
        dto.setDifficulty(c.getDifficulty());
        dto.setXpReward(c.getXpReward());
        dto.setTimeLimitMinutes(c.getTimeLimitMinutes());
        dto.setDailyChallenge(c.isDailyChallenge());
        dto.setActive(c.isActive());
        dto.setQuestionCount(questionRepository.countByChallengeId(c.getId()));
        dto.setCreatedBy(c.getCreatedBy());
        dto.setCreatedDate(c.getCreatedDate());
        return dto;
    }

    private ChallengeQuestionStudentDto toStudentQuestionDto(ChallengeQuestion q) {
        ChallengeQuestionStudentDto dto = new ChallengeQuestionStudentDto();
        dto.setId(q.getId());
        dto.setQuestionOrder(q.getQuestionOrder());
        dto.setPrompt(q.getPrompt());
        dto.setCodeSnippet(q.getCodeSnippet());
        dto.setSampleInput(q.getSampleInput());
        dto.setExpectedOutputHint(q.getExpectedOutputHint());
        dto.setOptionA(q.getOptionA());
        dto.setOptionB(q.getOptionB());
        dto.setOptionC(q.getOptionC());
        dto.setOptionD(q.getOptionD());
        dto.setAnswerMode(q.getExpectedTextAnswer() != null && !q.getExpectedTextAnswer().isBlank()
                ? "TEXT_OUTPUT" : "MCQ");
        dto.setPoints(q.getPoints());
        return dto;
    }

    private ChallengeQuestionAdminDto toAdminQuestionDto(ChallengeQuestion q) {
        ChallengeQuestionAdminDto dto = new ChallengeQuestionAdminDto();
        dto.setId(q.getId());
        dto.setChallengeId(q.getChallenge().getId());
        dto.setQuestionOrder(q.getQuestionOrder());
        dto.setPrompt(q.getPrompt());
        dto.setCodeSnippet(q.getCodeSnippet());
        dto.setSampleInput(q.getSampleInput());
        dto.setExpectedOutputHint(q.getExpectedOutputHint());
        dto.setOptionA(q.getOptionA());
        dto.setOptionB(q.getOptionB());
        dto.setOptionC(q.getOptionC());
        dto.setOptionD(q.getOptionD());
        dto.setCorrectOption(q.getCorrectOption());
        dto.setExpectedTextAnswer(q.getExpectedTextAnswer());
        dto.setExplanation(q.getExplanation());
        dto.setPoints(q.getPoints());
        return dto;
    }

    private ChallengeAttemptDto toAttemptDto(ChallengeAttempt a) {
        ChallengeAttemptDto dto = new ChallengeAttemptDto();
        dto.setId(a.getId());
        dto.setChallengeId(a.getChallenge().getId());
        dto.setChallengeTitle(a.getChallenge().getTitle());
        dto.setSkillCategory(a.getChallenge().getSkillCategory());
        dto.setSkillTopic(a.getChallenge().getSkillTopic());
        dto.setDifficulty(a.getChallenge().getDifficulty());
        dto.setSubmittedDate(a.getSubmittedDate());
        dto.setSubmittedAt(a.getSubmittedAt());
        dto.setScoreEarned(a.getScoreEarned());
        dto.setMaxScore(a.getMaxScore());
        dto.setCorrectCount(a.getCorrectCount());
        dto.setTotalQuestions(a.getTotalQuestions());
        dto.setAccuracyPercentage(a.getAccuracyPercentage());
        dto.setXpAwarded(a.getXpAwarded());
        dto.setTimeTakenSeconds(a.getTimeTakenSeconds());
        dto.setPassed(a.isPassed());
        return dto;
    }

    private StudentBadgeDto toBadgeDto(StudentBadge b) {
        return new StudentBadgeDto(b.getBadgeCode(), b.getBadgeName(), b.getDescription(), b.getEarnedDate());
    }

    private Optional<Student> tryResolveStudent(Authentication authentication) {
        if (authentication == null) {
            return Optional.empty();
        }
        return userRepository.findByUsername(authentication.getName())
                .flatMap(user -> studentRepository.findByUserId(user.getId())
                        .or(() -> studentRepository.findByEmailIgnoreCase(user.getEmail()))
                        .or(() -> studentRepository.findByRollNumberIgnoreCase(user.getUsername())));
    }

    private List<RoleSkillBreakdownDto> resolveRoleGapsForPersonalization(Long studentId, TargetJobRole targetRole) {
        Optional<RoleGapAssessment> latest = targetRole != null
                ? roleGapAssessmentRepository.findFirstByStudentIdAndTargetRoleOrderByAssessedAtDescIdDesc(studentId, targetRole)
                : roleGapAssessmentRepository.findFirstByStudentIdOrderByAssessedAtDescIdDesc(studentId);
        if (latest.isEmpty()) {
            return List.of();
        }
        try {
            List<RoleSkillBreakdownDto> breakdown = objectMapper.readValue(
                    latest.get().getSkillBreakdownJson(),
                    new TypeReference<List<RoleSkillBreakdownDto>>() {});
            return breakdown.stream().filter(b -> !b.isMet()).toList();
        } catch (Exception ex) {
            return List.of();
        }
    }
}
