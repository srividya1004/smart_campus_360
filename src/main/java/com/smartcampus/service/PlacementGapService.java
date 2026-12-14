package com.smartcampus.service;

import com.smartcampus.dto.DriveSkillRequirementDto;
import com.smartcampus.dto.LearningProgressUpdateDto;
import com.smartcampus.dto.LearningResourceDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.dto.PlacementGapAnalysisDto;
import com.smartcampus.dto.RecommendedResourceDto;
import com.smartcampus.dto.RoleAssessmentAnswerInputDto;
import com.smartcampus.dto.RoleAssessmentSubmitDto;
import com.smartcampus.dto.RoleGapHistorySummaryDto;
import com.smartcampus.dto.RoleGapResultDto;
import com.smartcampus.dto.RoleQuestionFeedbackDto;
import com.smartcampus.dto.RoleQuestionStudentDto;
import com.smartcampus.dto.RoleSkillBreakdownDto;
import com.smartcampus.dto.SkillGapItemDto;
import com.smartcampus.dto.StudentResourceProgressDto;
import com.smartcampus.dto.StudentSkillAssessmentDto;
import com.smartcampus.dto.TargetRoleSkillSpecDto;
import com.smartcampus.dto.TargetRoleSummaryDto;
import com.smartcampus.entity.DriveSkillRequirement;
import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.LearningProgressStatus;
import com.smartcampus.entity.LearningResource;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.ResourceCostType;
import com.smartcampus.entity.RoleAssessmentQuestion;
import com.smartcampus.entity.RoleGapAssessment;
import com.smartcampus.entity.RoleGapAssessmentAnswer;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentResourceProgress;
import com.smartcampus.entity.StudentSkillAssessment;
import com.smartcampus.entity.TargetJobRole;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.DriveSkillRequirementRepository;
import com.smartcampus.repository.LearningResourceRepository;
import com.smartcampus.repository.PlacementDriveRepository;
import com.smartcampus.repository.RoleAssessmentQuestionRepository;
import com.smartcampus.repository.RoleGapAssessmentAnswerRepository;
import com.smartcampus.repository.RoleGapAssessmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentResourceProgressRepository;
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
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PlacementGapService {

    private final StudentSkillAssessmentRepository skillAssessmentRepository;
    private final DriveSkillRequirementRepository driveRequirementRepository;
    private final LearningResourceRepository learningResourceRepository;
    private final StudentResourceProgressRepository resourceProgressRepository;
    private final PlacementDriveRepository driveRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final RoleAssessmentQuestionRepository roleQuestionRepository;
    private final RoleGapAssessmentRepository roleAssessmentRepository;
    private final RoleGapAssessmentAnswerRepository roleAnswerRepository;
    private final ObjectMapper objectMapper;

    public PlacementGapService(
            StudentSkillAssessmentRepository skillAssessmentRepository,
            DriveSkillRequirementRepository driveRequirementRepository,
            LearningResourceRepository learningResourceRepository,
            StudentResourceProgressRepository resourceProgressRepository,
            PlacementDriveRepository driveRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            RoleAssessmentQuestionRepository roleQuestionRepository,
            RoleGapAssessmentRepository roleAssessmentRepository,
            RoleGapAssessmentAnswerRepository roleAnswerRepository,
            ObjectMapper objectMapper) {
        this.skillAssessmentRepository = skillAssessmentRepository;
        this.driveRequirementRepository = driveRequirementRepository;
        this.learningResourceRepository = learningResourceRepository;
        this.resourceProgressRepository = resourceProgressRepository;
        this.driveRepository = driveRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.roleQuestionRepository = roleQuestionRepository;
        this.roleAssessmentRepository = roleAssessmentRepository;
        this.roleAnswerRepository = roleAnswerRepository;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    // ---- Role-Based Gap Analyzer (Target Roles, Role Questions, Assessments & History) ----

    public List<TargetRoleSummaryDto> getTargetRoles() {
        return Arrays.stream(TargetJobRole.values())
                .map(role -> {
                    List<RoleAssessmentQuestion> questions =
                            roleQuestionRepository.findByTargetRoleAndActiveTrueOrderByQuestionOrderAscIdAsc(role);
                    Map<String, TargetRoleSkillSpecDto> specs = new LinkedHashMap<>();
                    for (RoleAssessmentQuestion q : questions) {
                        specs.putIfAbsent(
                                q.getSkillName(),
                                new TargetRoleSkillSpecDto(q.getSkillName(), q.getSkillCategory(), q.getExpectedLevel()));
                    }
                    TargetRoleSummaryDto summary = new TargetRoleSummaryDto();
                    summary.setRole(role);
                    summary.setDisplayName(role.getDisplayName());
                    summary.setDescription(role.getDescription());
                    summary.setQuestionCount(questions.size());
                    summary.setExpectedSkills(new ArrayList<>(specs.values()));
                    return summary;
                })
                .toList();
    }

    public List<RoleQuestionStudentDto> getRoleQuestions(TargetJobRole role) {
        if (role == null) {
            throw new BadRequestException("Target job role is required");
        }
        return roleQuestionRepository.findByTargetRoleAndActiveTrueOrderByQuestionOrderAscIdAsc(role)
                .stream()
                .map(this::toRoleQuestionStudentDto)
                .toList();
    }

    @Transactional
    public RoleGapResultDto assessTargetRole(
            TargetJobRole role,
            RoleAssessmentSubmitDto submission,
            Authentication authentication) {
        if (role == null) {
            throw new BadRequestException("Target job role is required");
        }
        Student student = resolveAuthenticatedStudent(authentication);
        if (submission == null || submission.getAnswers() == null || submission.getAnswers().isEmpty()) {
            throw new BadRequestException("Assessment answers are required");
        }

        List<RoleAssessmentQuestion> activeQuestions =
                roleQuestionRepository.findByTargetRoleAndActiveTrueOrderByQuestionOrderAscIdAsc(role);
        if (activeQuestions.isEmpty()) {
            throw new BadRequestException("No assessment questions configured for role: " + role.getDisplayName());
        }

        Map<Long, RoleAssessmentQuestion> questionById = activeQuestions.stream()
                .collect(Collectors.toMap(RoleAssessmentQuestion::getId, Function.identity()));
        Map<Long, String> submittedOptions = new HashMap<>();
        for (RoleAssessmentAnswerInputDto input : submission.getAnswers()) {
            if (input.getQuestionId() == null || !questionById.containsKey(input.getQuestionId())) {
                throw new BadRequestException("Invalid question id for " + role.getDisplayName() + ": " + input.getQuestionId());
            }
            String option = normalizeOption(input.getSelectedOption());
            if (option == null) {
                throw new BadRequestException("Selected option must be A, B, C, or D");
            }
            submittedOptions.put(input.getQuestionId(), option);
        }

        if (submittedOptions.size() < activeQuestions.size()) {
            throw new BadRequestException("Please answer all " + activeQuestions.size()
                    + " questions before submitting the assessment");
        }

        int correctCount = 0;
        Map<String, SkillAccumulator> skillAcc = new LinkedHashMap<>();
        List<RoleQuestionFeedbackDto> feedbackList = new ArrayList<>();
        List<RoleGapAssessmentAnswer> answerEntities = new ArrayList<>();

        for (RoleAssessmentQuestion q : activeQuestions) {
            String submittedOption = submittedOptions.get(q.getId());
            String correctOption = q.getCorrectOption() != null ? q.getCorrectOption().trim().toUpperCase() : "";
            boolean isCorrect = !correctOption.isEmpty() && correctOption.equals(submittedOption);
            if (isCorrect) {
                correctCount++;
            }

            SkillAccumulator acc = skillAcc.computeIfAbsent(
                    q.getSkillName(),
                    k -> new SkillAccumulator(q.getSkillCategory(), q.getSkillName(), q.getExpectedLevel()));
            acc.total++;
            if (isCorrect) {
                acc.correct++;
            }

            RoleQuestionFeedbackDto fb = new RoleQuestionFeedbackDto();
            fb.setQuestionId(q.getId());
            fb.setSkillName(q.getSkillName());
            fb.setPrompt(q.getPrompt());
            fb.setSubmittedOption(submittedOption);
            fb.setCorrectOption(correctOption);
            fb.setCorrect(isCorrect);
            fb.setExplanation(q.getExplanation());
            feedbackList.add(fb);

            RoleGapAssessmentAnswer ansEntity = new RoleGapAssessmentAnswer();
            ansEntity.setQuestion(q);
            ansEntity.setSkillName(q.getSkillName());
            ansEntity.setSelectedOption(submittedOption);
            ansEntity.setCorrect(isCorrect);
            answerEntities.add(ansEntity);
        }

        List<RoleSkillBreakdownDto> breakdown = new ArrayList<>();
        List<String> strongAreas = new ArrayList<>();
        List<String> improvementAreas = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        double fulfillmentSum = 0.0;
        LocalDate today = LocalDate.now();

        for (SkillAccumulator acc : skillAcc.values()) {
            double scorePct = roundTwo((acc.correct * 100.0) / acc.total);
            int currentLevel = mapScorePercentageToLevel(scorePct);
            int gapPoints = Math.max(0, acc.expectedLevel - currentLevel);
            GapSeverity severity = computeSeverity(gapPoints);
            boolean met = gapPoints == 0;
            double fulfillment = roundTwo(Math.min(100.0, (currentLevel * 100.0) / acc.expectedLevel));
            fulfillmentSum += fulfillment;

            String recText = buildRoleSkillRecommendation(acc.skillName, currentLevel, acc.expectedLevel, gapPoints, severity);
            RoleSkillBreakdownDto item = new RoleSkillBreakdownDto();
            item.setSkillName(acc.skillName);
            item.setSkillCategory(acc.skillCategory);
            item.setExpectedLevel(acc.expectedLevel);
            item.setCurrentLevel(currentLevel);
            item.setScorePercentage(scorePct);
            item.setFulfillmentPercentage(fulfillment);
            item.setGapPoints(gapPoints);
            item.setMet(met);
            item.setSeverity(severity);
            item.setRecommendation(recText);
            breakdown.add(item);

            if (met) {
                strongAreas.add(acc.skillName + " (" + currentLevel + "/" + acc.expectedLevel + ")");
            } else {
                improvementAreas.add(acc.skillName + " (Current " + currentLevel + " vs Expected " + acc.expectedLevel + ")");
                recommendations.add(recText);
            }

            syncStudentSkillAssessment(student, acc.skillCategory, acc.skillName, currentLevel, today, role, scorePct);
        }

        double readinessScore = breakdown.isEmpty() ? 0.0 : roundTwo(fulfillmentSum / breakdown.size());
        if (recommendations.isEmpty()) {
            recommendations.add("All evaluated competencies meet or exceed expected levels for "
                    + role.getDisplayName() + ". Continue practicing timed challenges to stay interview-ready.");
        }

        Instant now = Instant.now();
        RoleGapAssessment savedAssessment = new RoleGapAssessment();
        savedAssessment.setStudent(student);
        savedAssessment.setTargetRole(role);
        savedAssessment.setTargetRoleLabel(role.getDisplayName());
        savedAssessment.setOverallReadinessScore(readinessScore);
        savedAssessment.setTotalQuestions(activeQuestions.size());
        savedAssessment.setCorrectAnswers(correctCount);
        savedAssessment.setStrongAreasSummary(String.join(", ", strongAreas));
        savedAssessment.setImprovementAreasSummary(String.join(", ", improvementAreas));
        savedAssessment.setSkillBreakdownJson(objectMapper.writeValueAsString(breakdown));
        savedAssessment.setRecommendationsJson(objectMapper.writeValueAsString(recommendations));
        savedAssessment.setAssessedAt(now);
        savedAssessment = roleAssessmentRepository.save(savedAssessment);

        for (RoleGapAssessmentAnswer ans : answerEntities) {
            ans.setAssessment(savedAssessment);
        }
        roleAnswerRepository.saveAll(answerEntities);

        List<RecommendedResourceDto> resources = buildRecommendedResources(toGapTargetsFromRole(breakdown), student.getId());

        RoleGapResultDto result = new RoleGapResultDto();
        result.setAssessmentId(savedAssessment.getId());
        result.setStudentId(student.getId());
        result.setStudentName(student.getName());
        result.setStudentRollNumber(student.getRollNumber());
        result.setTargetRole(role);
        result.setTargetRoleLabel(role.getDisplayName());
        result.setAssessedAt(now);
        result.setOverallReadinessScore(readinessScore);
        result.setTotalQuestions(activeQuestions.size());
        result.setCorrectAnswers(correctCount);
        result.setReadinessExplanation(buildRoleReadinessExplanation(
                role, correctCount, activeQuestions.size(), breakdown.size(), strongAreas.size(), improvementAreas.size(), readinessScore));
        result.setSkillBreakdown(breakdown);
        result.setStrongAreas(strongAreas);
        result.setImprovementAreas(improvementAreas);
        result.setRecommendations(recommendations);
        result.setRecommendedResources(resources);
        result.setAnswerFeedback(feedbackList);
        return result;
    }

    public List<RoleGapHistorySummaryDto> getMyRoleAssessmentHistory(Authentication authentication) {
        Student student = resolveAuthenticatedStudent(authentication);
        return roleAssessmentRepository.findByStudentIdOrderByAssessedAtDescIdDesc(student.getId())
                .stream()
                .map(this::toRoleHistorySummaryDto)
                .toList();
    }

    public RoleGapResultDto getMyRoleAssessmentDetail(Long assessmentId, Authentication authentication) {
        validateId(assessmentId, "Assessment id");
        Student student = resolveAuthenticatedStudent(authentication);
        RoleGapAssessment assessment = roleAssessmentRepository.findWithStudentById(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Role gap assessment not found with id: " + assessmentId));

        if (!assessment.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("Students can view only their own placement gap assessments");
        }

        List<RoleSkillBreakdownDto> breakdown = objectMapper.readValue(
                assessment.getSkillBreakdownJson(),
                new TypeReference<List<RoleSkillBreakdownDto>>() {});
        List<String> recommendations = objectMapper.readValue(
                assessment.getRecommendationsJson(),
                new TypeReference<List<String>>() {});

        List<String> strongAreas = breakdown.stream()
                .filter(RoleSkillBreakdownDto::isMet)
                .map(b -> b.getSkillName() + " (" + b.getCurrentLevel() + "/" + b.getExpectedLevel() + ")")
                .toList();
        List<String> improvementAreas = breakdown.stream()
                .filter(b -> !b.isMet())
                .map(b -> b.getSkillName() + " (Current " + b.getCurrentLevel() + " vs Expected " + b.getExpectedLevel() + ")")
                .toList();

        List<RoleQuestionFeedbackDto> feedback = roleAnswerRepository.findByAssessmentIdOrderByIdAsc(assessmentId)
                .stream()
                .map(ans -> {
                    RoleAssessmentQuestion q = ans.getQuestion();
                    RoleQuestionFeedbackDto fb = new RoleQuestionFeedbackDto();
                    fb.setQuestionId(q.getId());
                    fb.setSkillName(ans.getSkillName());
                    fb.setPrompt(q.getPrompt());
                    fb.setSubmittedOption(ans.getSelectedOption());
                    fb.setCorrectOption(q.getCorrectOption());
                    fb.setCorrect(ans.isCorrect());
                    fb.setExplanation(q.getExplanation());
                    return fb;
                })
                .toList();

        List<RecommendedResourceDto> resources = buildRecommendedResources(toGapTargetsFromRole(breakdown), student.getId());

        RoleGapResultDto dto = new RoleGapResultDto();
        dto.setAssessmentId(assessment.getId());
        dto.setStudentId(student.getId());
        dto.setStudentName(student.getName());
        dto.setStudentRollNumber(student.getRollNumber());
        dto.setTargetRole(assessment.getTargetRole());
        dto.setTargetRoleLabel(assessment.getTargetRoleLabel());
        dto.setAssessedAt(assessment.getAssessedAt());
        dto.setOverallReadinessScore(assessment.getOverallReadinessScore());
        dto.setTotalQuestions(assessment.getTotalQuestions());
        dto.setCorrectAnswers(assessment.getCorrectAnswers());
        dto.setReadinessExplanation(buildRoleReadinessExplanation(
                assessment.getTargetRole(),
                assessment.getCorrectAnswers(),
                assessment.getTotalQuestions(),
                breakdown.size(),
                strongAreas.size(),
                improvementAreas.size(),
                assessment.getOverallReadinessScore()));
        dto.setSkillBreakdown(breakdown);
        dto.setStrongAreas(strongAreas);
        dto.setImprovementAreas(improvementAreas);
        dto.setRecommendations(recommendations);
        dto.setRecommendedResources(resources);
        dto.setAnswerFeedback(feedback);
        return dto;
    }

    // ---- Drives lookup for Gap Analyzer (kept for Stage 1-3 regression tests) ----

    public List<PlacementDriveDto> getAvailableDrives() {
        return driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc()
                .stream()
                .map(this::toDriveDto)
                .toList();
    }

    // ---- Student Skill Assessments (strictly own profile) ----

    public List<StudentSkillAssessmentDto> getMySkills(Authentication authentication) {
        Student student = resolveAuthenticatedStudent(authentication);
        return skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(student.getId())
                .stream()
                .map(this::toSkillDto)
                .toList();
    }

    @Transactional
    public StudentSkillAssessmentDto createMySkill(StudentSkillAssessmentDto dto, Authentication authentication) {
        Student student = resolveAuthenticatedStudent(authentication);
        String skillName = normalizeRequired(dto.getSkillName());
        validateProficiencyLevel(dto.getProficiencyLevel(), "Proficiency level");

        if (skillAssessmentRepository.existsByStudentIdAndSkillCategoryAndSkillNameIgnoreCase(
                student.getId(), dto.getSkillCategory(), skillName)) {
            throw new ConflictException(
                    "Skill assessment for '" + skillName + "' in " + dto.getSkillCategory() + " already exists");
        }

        StudentSkillAssessment entity = new StudentSkillAssessment();
        entity.setStudent(student);
        entity.setSkillCategory(dto.getSkillCategory());
        entity.setSkillName(skillName);
        entity.setProficiencyLevel(dto.getProficiencyLevel());
        entity.setNotes(normalizeOptional(dto.getNotes()));
        entity.setLastAssessedDate(LocalDate.now());

        return toSkillDto(skillAssessmentRepository.save(entity));
    }

    @Transactional
    public StudentSkillAssessmentDto updateMySkill(
            Long id,
            StudentSkillAssessmentDto dto,
            Authentication authentication) {
        validateId(id, "Skill assessment id");
        Student student = resolveAuthenticatedStudent(authentication);
        StudentSkillAssessment existing = skillAssessmentRepository.findWithStudentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Skill assessment not found with id: " + id));

        if (!existing.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("Students can manage only their own skill assessments");
        }

        String skillName = normalizeRequired(dto.getSkillName());
        validateProficiencyLevel(dto.getProficiencyLevel(), "Proficiency level");

        if (skillAssessmentRepository.existsByStudentIdAndSkillCategoryAndSkillNameIgnoreCaseAndIdNot(
                student.getId(), dto.getSkillCategory(), skillName, id)) {
            throw new ConflictException(
                    "Skill assessment for '" + skillName + "' in " + dto.getSkillCategory() + " already exists");
        }

        existing.setSkillCategory(dto.getSkillCategory());
        existing.setSkillName(skillName);
        existing.setProficiencyLevel(dto.getProficiencyLevel());
        existing.setNotes(normalizeOptional(dto.getNotes()));
        existing.setLastAssessedDate(LocalDate.now());

        return toSkillDto(skillAssessmentRepository.save(existing));
    }

    @Transactional
    public void deleteMySkill(Long id, Authentication authentication) {
        validateId(id, "Skill assessment id");
        Student student = resolveAuthenticatedStudent(authentication);
        StudentSkillAssessment existing = skillAssessmentRepository.findWithStudentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Skill assessment not found with id: " + id));

        if (!existing.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("Students can delete only their own skill assessments");
        }
        skillAssessmentRepository.deleteById(id);
    }

    // ---- Drive Skill Requirements (Admin & Faculty CRUD; Student read) ----

    public List<DriveSkillRequirementDto> getDriveRequirements(Long driveId) {
        validateId(driveId, "Drive id");
        if (!driveRepository.existsById(driveId)) {
            throw new ResourceNotFoundException("Placement drive not found with id: " + driveId);
        }
        return driveRequirementRepository.findByPlacementDriveIdOrderBySkillCategoryAscSkillNameAsc(driveId)
                .stream()
                .map(this::toRequirementDto)
                .toList();
    }

    @Transactional
    public DriveSkillRequirementDto addDriveRequirement(
            Long driveId,
            DriveSkillRequirementDto dto,
            Authentication authentication) {
        validateId(driveId, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));

        String skillName = normalizeRequired(dto.getSkillName());
        validateProficiencyLevel(dto.getRequiredLevel(), "Required proficiency level");

        if (driveRequirementRepository.existsByPlacementDriveIdAndSkillCategoryAndSkillNameIgnoreCase(
                driveId, dto.getSkillCategory(), skillName)) {
            throw new ConflictException(
                    "Requirement '" + skillName + "' already exists for this placement drive");
        }

        DriveSkillRequirement entity = new DriveSkillRequirement();
        entity.setPlacementDrive(drive);
        entity.setSkillCategory(dto.getSkillCategory());
        entity.setSkillName(skillName);
        entity.setRequiredLevel(dto.getRequiredLevel());
        entity.setMandatory(dto.isMandatory());
        entity.setUpdatedBy(authentication != null ? authentication.getName() : "admin");

        return toRequirementDto(driveRequirementRepository.save(entity));
    }

    @Transactional
    public DriveSkillRequirementDto updateDriveRequirement(
            Long requirementId,
            DriveSkillRequirementDto dto,
            Authentication authentication) {
        validateId(requirementId, "Requirement id");
        DriveSkillRequirement existing = driveRequirementRepository.findWithDriveById(requirementId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Drive skill requirement not found with id: " + requirementId));

        String skillName = normalizeRequired(dto.getSkillName());
        validateProficiencyLevel(dto.getRequiredLevel(), "Required proficiency level");

        if (driveRequirementRepository.existsByPlacementDriveIdAndSkillCategoryAndSkillNameIgnoreCaseAndIdNot(
                existing.getPlacementDrive().getId(), dto.getSkillCategory(), skillName, requirementId)) {
            throw new ConflictException(
                    "Requirement '" + skillName + "' already exists for this placement drive");
        }

        existing.setSkillCategory(dto.getSkillCategory());
        existing.setSkillName(skillName);
        existing.setRequiredLevel(dto.getRequiredLevel());
        existing.setMandatory(dto.isMandatory());
        existing.setUpdatedBy(authentication != null ? authentication.getName() : "admin");

        return toRequirementDto(driveRequirementRepository.save(existing));
    }

    @Transactional
    public void deleteDriveRequirement(Long requirementId) {
        validateId(requirementId, "Requirement id");
        if (!driveRequirementRepository.existsById(requirementId)) {
            throw new ResourceNotFoundException("Drive skill requirement not found with id: " + requirementId);
        }
        driveRequirementRepository.deleteById(requirementId);
    }

    // ---- Learning Resource Catalogue (Admin/Faculty manage; Students browse active) ----

    public List<LearningResourceDto> getLearningResources(
            boolean includeInactive,
            SkillCategory categoryFilter,
            Authentication authentication) {
        boolean canSeeInactive = includeInactive
                && (hasRole(authentication, "ROLE_ADMIN") || hasRole(authentication, "ROLE_FACULTY"));

        List<LearningResource> list = canSeeInactive
                ? learningResourceRepository.findAllByOrderBySkillCategoryAscTargetLevelAscTitleAsc()
                : learningResourceRepository.findByActiveTrueOrderBySkillCategoryAscTargetLevelAscTitleAsc();

        return list.stream()
                .filter(res -> categoryFilter == null || res.getSkillCategory() == categoryFilter)
                .map(this::toResourceDto)
                .toList();
    }

    @Transactional
    public LearningResourceDto createLearningResource(
            LearningResourceDto dto,
            Authentication authentication) {
        String url = normalizeRequired(dto.getUrl());
        if (learningResourceRepository.findByUrlIgnoreCase(url).isPresent()) {
            throw new ConflictException("A learning resource with this URL already exists");
        }

        LearningResource entity = new LearningResource();
        applyResourceFields(dto, entity, url);
        entity.setVerifiedStarter(false);
        entity.setCreatedBy(authentication != null ? authentication.getName() : "admin");

        return toResourceDto(learningResourceRepository.save(entity));
    }

    @Transactional
    public LearningResourceDto updateLearningResource(Long id, LearningResourceDto dto) {
        validateId(id, "Resource id");
        LearningResource existing = learningResourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learning resource not found with id: " + id));

        String url = normalizeRequired(dto.getUrl());
        if (learningResourceRepository.existsByUrlIgnoreCaseAndIdNot(url, id)) {
            throw new ConflictException("A learning resource with this URL already exists");
        }

        applyResourceFields(dto, existing, url);
        return toResourceDto(learningResourceRepository.save(existing));
    }

    @Transactional
    public LearningResourceDto setLearningResourceActive(Long id, boolean active) {
        validateId(id, "Resource id");
        LearningResource existing = learningResourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learning resource not found with id: " + id));
        existing.setActive(active);
        return toResourceDto(learningResourceRepository.save(existing));
    }

    // ---- Student Learning Progress (strictly separate from Skill Assessments) ----

    public List<StudentResourceProgressDto> getMyProgress(Authentication authentication) {
        Student student = resolveAuthenticatedStudent(authentication);
        return resourceProgressRepository.findByStudentIdOrderByUpdatedDateDescIdDesc(student.getId())
                .stream()
                .map(this::toProgressDto)
                .toList();
    }

    @Transactional
    public StudentResourceProgressDto updateMyProgress(
            Long resourceId,
            LearningProgressUpdateDto dto,
            Authentication authentication) {
        validateId(resourceId, "Resource id");
        Student student = resolveAuthenticatedStudent(authentication);
        LearningResource resource = learningResourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning resource not found with id: " + resourceId));

        if (!resource.isActive()) {
            throw new BadRequestException("Cannot track progress on an inactive learning resource");
        }

        LocalDate today = LocalDate.now();
        StudentResourceProgress progress = resourceProgressRepository
                .findByStudentIdAndLearningResourceId(student.getId(), resourceId)
                .orElseGet(() -> {
                    StudentResourceProgress created = new StudentResourceProgress();
                    created.setStudent(student);
                    created.setLearningResource(resource);
                    return created;
                });

        progress.setStatus(dto.getStatus());
        progress.setUpdatedDate(today);
        progress.setStudentNotes(normalizeOptional(dto.getStudentNotes()));

        if (dto.getStatus() == LearningProgressStatus.IN_PROGRESS && progress.getStartedDate() == null) {
            progress.setStartedDate(today);
        } else if (dto.getStatus() == LearningProgressStatus.COMPLETED) {
            if (progress.getStartedDate() == null) {
                progress.setStartedDate(today);
            }
            progress.setCompletedDate(today);
        } else if (dto.getStatus() == LearningProgressStatus.NOT_STARTED) {
            progress.setStartedDate(null);
            progress.setCompletedDate(null);
        }

        return toProgressDto(resourceProgressRepository.save(progress));
    }

    // ---- Gap Analysis & Personalized Learning Resource Matching ----

    public PlacementGapAnalysisDto analyzeDriveGap(Long driveId, Authentication authentication) {
        validateId(driveId, "Drive id");
        Student student = resolveAuthenticatedStudent(authentication);
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));

        List<DriveSkillRequirement> requirements =
                driveRequirementRepository.findByPlacementDriveIdOrderBySkillCategoryAscSkillNameAsc(driveId);
        List<StudentSkillAssessment> assessments =
                skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(student.getId());

        PlacementGapAnalysisDto analysis = new PlacementGapAnalysisDto();
        analysis.setDriveId(drive.getId());
        analysis.setCompanyName(drive.getCompany().getCompanyName());
        analysis.setJobRole(drive.getJobRole());
        analysis.setStudentId(student.getId());
        analysis.setStudentName(student.getName());
        analysis.setStudentRollNumber(student.getRollNumber());
        analysis.setStudentAssessmentsAvailable(!assessments.isEmpty());

        if (requirements.isEmpty()) {
            analysis.setRequirementsAvailable(false);
            analysis.setTotalRequiredSkills(0);
            analysis.setMetSkillsCount(0);
            analysis.setGapSkillsCount(0);
            analysis.setMissingSkillsCount(0);
            analysis.setReadinessPercentage(null);
            analysis.setReadinessExplanation(
                    "No skill requirements have been configured for this placement drive yet.");
            analysis.setSkillGaps(List.of());
            analysis.setMissingSkills(List.of());
            analysis.setImprovementActions(List.of(
                    "Ask your Placement Cell or Faculty coordinator to define skill requirements for this drive."));
            analysis.setRecommendedResources(List.of());
            return analysis;
        }

        analysis.setRequirementsAvailable(true);
        analysis.setTotalRequiredSkills(requirements.size());

        List<SkillGapItemDto> gaps = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        List<String> improvementActions = new ArrayList<>();
        double fulfillmentSum = 0.0;
        int metCount = 0;

        for (DriveSkillRequirement req : requirements) {
            Optional<StudentSkillAssessment> match = findMatchingAssessment(assessments, req);
            int currentLevel = match.map(StudentSkillAssessment::getProficiencyLevel).orElse(0);
            boolean missing = match.isEmpty();
            int requiredLevel = req.getRequiredLevel();
            int gapPoints = Math.max(0, requiredLevel - currentLevel);
            GapSeverity severity = computeSeverity(gapPoints);
            boolean met = gapPoints == 0;
            double fulfillment = roundTwo(Math.min(100.0, (currentLevel * 100.0) / requiredLevel));

            fulfillmentSum += fulfillment;
            if (met) {
                metCount++;
            } else if (missing) {
                missingSkills.add(req.getSkillName() + " (" + req.getSkillCategory() + ")");
            }

            SkillGapItemDto item = new SkillGapItemDto();
            item.setRequirementId(req.getId());
            item.setSkillCategory(req.getSkillCategory());
            item.setSkillName(req.getSkillName());
            item.setMandatory(req.isMandatory());
            item.setCurrentLevel(currentLevel);
            item.setRequiredLevel(requiredLevel);
            item.setGapPoints(gapPoints);
            item.setFulfillmentPercentage(fulfillment);
            item.setMet(met);
            item.setMissingAssessment(missing);
            item.setSeverity(severity);
            item.setRecommendation(buildSkillRecommendation(req, currentLevel, gapPoints, missing, severity));
            gaps.add(item);

            if (!met) {
                improvementActions.add(item.getRecommendation());
            }
        }

        double readinessPct = roundTwo(fulfillmentSum / requirements.size());
        int gapCount = requirements.size() - metCount;

        analysis.setMetSkillsCount(metCount);
        analysis.setGapSkillsCount(gapCount);
        analysis.setMissingSkillsCount(missingSkills.size());
        analysis.setReadinessPercentage(readinessPct);
        analysis.setSkillGaps(gaps);
        analysis.setMissingSkills(missingSkills);

        if (gapCount == 0) {
            analysis.setImprovementActions(List.of(
                    "You meet or exceed all defined skill requirements for this drive. Practice timed mock interviews before drive day."));
        } else {
            if (!analysis.isStudentAssessmentsAvailable()) {
                improvementActions.add(0,
                        "No self-assessed skills are recorded yet. Add your current skill levels to calculate accurate readiness and tailored resources.");
            }
            analysis.setImprovementActions(improvementActions);
        }

        analysis.setReadinessExplanation(buildReadinessExplanation(
                requirements.size(), metCount, gapCount, missingSkills.size(), readinessPct));
        analysis.setRecommendedResources(buildRecommendedResources(toGapTargetsFromDrive(gaps), student.getId()));

        return analysis;
    }

    private List<GapResourceTarget> toGapTargetsFromDrive(List<SkillGapItemDto> gaps) {
        return gaps.stream()
                .filter(g -> !g.isMet())
                .map(g -> new GapResourceTarget(
                        g.getSkillCategory(),
                        g.getSkillName(),
                        g.getCurrentLevel(),
                        g.getRequiredLevel(),
                        g.getSeverity(),
                        g.isMandatory()))
                .toList();
    }

    private List<GapResourceTarget> toGapTargetsFromRole(List<RoleSkillBreakdownDto> breakdown) {
        return breakdown.stream()
                .filter(b -> !b.isMet())
                .map(b -> new GapResourceTarget(
                        b.getSkillCategory(),
                        b.getSkillName(),
                        b.getCurrentLevel(),
                        b.getExpectedLevel(),
                        b.getSeverity(),
                        true))
                .toList();
    }

    private List<RecommendedResourceDto> buildRecommendedResources(List<GapResourceTarget> gappedSkills, Long studentId) {
        List<GapResourceTarget> sortedGaps = gappedSkills.stream()
                .sorted(Comparator.comparingInt((GapResourceTarget g) -> severityWeight(g.severity())).reversed()
                        .thenComparing(Comparator.comparing(GapResourceTarget::mandatory).reversed()))
                .toList();

        if (sortedGaps.isEmpty()) {
            return List.of();
        }

        List<LearningResource> activeResources =
                learningResourceRepository.findByActiveTrueOrderBySkillCategoryAscTargetLevelAscTitleAsc();
        Map<Long, StudentResourceProgress> progressByResourceId = resourceProgressRepository
                .findByStudentIdOrderByUpdatedDateDescIdDesc(studentId)
                .stream()
                .collect(Collectors.toMap(
                        p -> p.getLearningResource().getId(),
                        Function.identity(),
                        (a, b) -> a));

        Map<Long, RecommendedResourceDto> matchedByResourceId = new LinkedHashMap<>();

        for (GapResourceTarget gap : sortedGaps) {
            SkillLevelLabel desiredLevel = mapLevelLabel(gap.currentLevel());

            List<LearningResource> candidates = activeResources.stream()
                    .filter(res -> res.getSkillCategory() == gap.skillCategory())
                    .sorted(Comparator
                            .comparing((LearningResource r) -> !topicsMatch(r.getSkillTopic(), gap.skillName()))
                            .thenComparing((LearningResource r) -> r.getTargetLevel() != desiredLevel)
                            .thenComparing(LearningResource::getTargetLevel)
                            .thenComparing(LearningResource::getTitle))
                    .toList();

            boolean hasExactTopicCandidate = candidates.stream()
                    .anyMatch(c -> topicsMatch(c.getSkillTopic(), gap.skillName()));

            for (LearningResource res : candidates) {
                if (matchedByResourceId.containsKey(res.getId())) {
                    continue;
                }
                if (hasExactTopicCandidate && !topicsMatch(res.getSkillTopic(), gap.skillName())) {
                    continue;
                }

                StudentResourceProgress progress = progressByResourceId.get(res.getId());
                RecommendedResourceDto rec = new RecommendedResourceDto();
                rec.setResourceId(res.getId());
                rec.setSkillCategory(res.getSkillCategory());
                rec.setSkillTopic(res.getSkillTopic());
                rec.setTargetSkillName(gap.skillName());
                rec.setGapSeverity(gap.severity());
                rec.setPriorityRank(matchedByResourceId.size() + 1);
                rec.setTitle(res.getTitle());
                rec.setPlatform(res.getPlatform());
                rec.setDescription(res.getDescription());
                rec.setResourceType(res.getResourceType());
                rec.setTargetLevel(res.getTargetLevel());
                rec.setUrl(res.getUrl());
                rec.setCostType(res.getCostType());
                rec.setPracticeExercise(res.getPracticeExercise());
                rec.setProgressStatus(progress != null ? progress.getStatus() : LearningProgressStatus.NOT_STARTED);
                rec.setUpdatedDate(progress != null ? progress.getUpdatedDate() : null);
                rec.setMatchReason(String.format(
                        "Prioritized for %s (%s gap: level %d vs expected %d; suited for %s learners)",
                        gap.skillName(), gap.severity(), gap.currentLevel(),
                        gap.expectedLevel(), desiredLevel));

                matchedByResourceId.put(res.getId(), rec);
            }
        }

        return new ArrayList<>(matchedByResourceId.values());
    }

    private Optional<StudentSkillAssessment> findMatchingAssessment(
            List<StudentSkillAssessment> assessments,
            DriveSkillRequirement req) {
        String target = req.getSkillName().trim();
        Optional<StudentSkillAssessment> exactInCategory = assessments.stream()
                .filter(a -> a.getSkillCategory() == req.getSkillCategory()
                        && a.getSkillName().trim().equalsIgnoreCase(target))
                .findFirst();
        if (exactInCategory.isPresent()) {
            return exactInCategory;
        }
        return assessments.stream()
                .filter(a -> a.getSkillName().trim().equalsIgnoreCase(target))
                .findFirst();
    }

    private boolean topicsMatch(String resourceTopic, String requiredSkill) {
        if (resourceTopic == null || requiredSkill == null) {
            return false;
        }
        String topic = resourceTopic.trim().toLowerCase();
        String skill = requiredSkill.trim().toLowerCase();
        if (topic.equals(skill)) {
            return true;
        }
        if (topic.length() >= 3 && skill.contains(topic)) {
            return true;
        }
        return skill.length() >= 3 && topic.contains(skill);
    }

    private GapSeverity computeSeverity(int gapPoints) {
        if (gapPoints <= 0) {
            return GapSeverity.NONE;
        }
        if (gapPoints == 1) {
            return GapSeverity.LOW;
        }
        if (gapPoints == 2) {
            return GapSeverity.MEDIUM;
        }
        return GapSeverity.HIGH;
    }

    private int severityWeight(GapSeverity severity) {
        return switch (severity) {
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
            case NONE -> 0;
        };
    }

    private SkillLevelLabel mapLevelLabel(int level) {
        if (level <= 2) {
            return SkillLevelLabel.BEGINNER;
        }
        if (level == 3) {
            return SkillLevelLabel.INTERMEDIATE;
        }
        return SkillLevelLabel.ADVANCED;
    }

    private String buildSkillRecommendation(
            DriveSkillRequirement req,
            int currentLevel,
            int gapPoints,
            boolean missing,
            GapSeverity severity) {
        if (gapPoints == 0) {
            return String.format("%s meets the drive requirement (%d/%d).",
                    req.getSkillName(), currentLevel, req.getRequiredLevel());
        }
        if (missing) {
            return String.format(
                    "[%s GAP] %s is not yet assessed (required: %d/5). Start with Beginner resources, practice core exercises, and assess your level.",
                    severity, req.getSkillName(), req.getRequiredLevel());
        }
        SkillLevelLabel label = mapLevelLabel(currentLevel);
        return String.format(
                "[%s GAP] %s is at %d/5 vs required %d/5. Focus on %s practice resources and re-assess once completed.",
                severity, req.getSkillName(), currentLevel, req.getRequiredLevel(), label);
    }

    private String buildReadinessExplanation(
            int total,
            int metCount,
            int gapCount,
            int missingCount,
            double readinessPct) {
        return String.format(
                "Evaluated %d required skill(s): %d met, %d with skill gaps (%d unassessed). Each skill score equals min(100%%, currentLevel / requiredLevel * 100%%), averaging %.2f%%.",
                total, metCount, gapCount, missingCount, readinessPct);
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

    private void applyResourceFields(LearningResourceDto dto, LearningResource target, String url) {
        target.setSkillCategory(dto.getSkillCategory());
        target.setSkillTopic(normalizeRequired(dto.getSkillTopic()));
        target.setTitle(normalizeRequired(dto.getTitle()));
        target.setPlatform(normalizeRequired(dto.getPlatform()));
        target.setDescription(normalizeRequired(dto.getDescription()));
        target.setResourceType(dto.getResourceType());
        target.setTargetLevel(dto.getTargetLevel());
        target.setUrl(url);
        target.setCostType(dto.getCostType() != null ? dto.getCostType() : ResourceCostType.UNSPECIFIED);
        target.setPracticeExercise(normalizeOptional(dto.getPracticeExercise()));
        target.setActive(dto.isActive());
    }

    private void validateProficiencyLevel(Integer level, String label) {
        if (level == null || level < 1 || level > 5) {
            throw new BadRequestException(label + " must be between 1 and 5");
        }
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

    private PlacementDriveDto toDriveDto(PlacementDrive drive) {
        PlacementDriveDto dto = new PlacementDriveDto();
        dto.setId(drive.getId());
        dto.setCompanyId(drive.getCompany().getId());
        dto.setCompanyName(drive.getCompany().getCompanyName());
        dto.setCompanyLocation(drive.getCompany().getLocation());
        dto.setJobRole(drive.getJobRole());
        dto.setEligibilityCriteria(drive.getEligibilityCriteria());
        dto.setMinimumCgpa(drive.getMinimumCgpa());
        dto.setEligibleDepartment(drive.getEligibleDepartment());
        dto.setEligibleSemester(drive.getEligibleSemester());
        dto.setApplicationDeadline(drive.getApplicationDeadline());
        dto.setDriveDate(drive.getDriveDate());
        dto.setStatus(drive.getStatus());
        return dto;
    }

    private StudentSkillAssessmentDto toSkillDto(StudentSkillAssessment entity) {
        StudentSkillAssessmentDto dto = new StudentSkillAssessmentDto();
        dto.setId(entity.getId());
        dto.setStudentId(entity.getStudent().getId());
        dto.setStudentName(entity.getStudent().getName());
        dto.setStudentRollNumber(entity.getStudent().getRollNumber());
        dto.setSkillCategory(entity.getSkillCategory());
        dto.setSkillName(entity.getSkillName());
        dto.setProficiencyLevel(entity.getProficiencyLevel());
        dto.setProficiencyLabel(mapLevelLabel(entity.getProficiencyLevel()));
        dto.setNotes(entity.getNotes());
        dto.setLastAssessedDate(entity.getLastAssessedDate());
        return dto;
    }

    private DriveSkillRequirementDto toRequirementDto(DriveSkillRequirement entity) {
        DriveSkillRequirementDto dto = new DriveSkillRequirementDto();
        dto.setId(entity.getId());
        dto.setDriveId(entity.getPlacementDrive().getId());
        dto.setCompanyName(entity.getPlacementDrive().getCompany().getCompanyName());
        dto.setJobRole(entity.getPlacementDrive().getJobRole());
        dto.setSkillCategory(entity.getSkillCategory());
        dto.setSkillName(entity.getSkillName());
        dto.setRequiredLevel(entity.getRequiredLevel());
        dto.setMandatory(entity.isMandatory());
        dto.setUpdatedBy(entity.getUpdatedBy());
        return dto;
    }

    private LearningResourceDto toResourceDto(LearningResource entity) {
        LearningResourceDto dto = new LearningResourceDto();
        dto.setId(entity.getId());
        dto.setSkillCategory(entity.getSkillCategory());
        dto.setSkillTopic(entity.getSkillTopic());
        dto.setTitle(entity.getTitle());
        dto.setPlatform(entity.getPlatform());
        dto.setDescription(entity.getDescription());
        dto.setResourceType(entity.getResourceType());
        dto.setTargetLevel(entity.getTargetLevel());
        dto.setUrl(entity.getUrl());
        dto.setCostType(entity.getCostType());
        dto.setPracticeExercise(entity.getPracticeExercise());
        dto.setActive(entity.isActive());
        dto.setVerifiedStarter(entity.isVerifiedStarter());
        return dto;
    }

    private StudentResourceProgressDto toProgressDto(StudentResourceProgress entity) {
        StudentResourceProgressDto dto = new StudentResourceProgressDto();
        dto.setId(entity.getId());
        dto.setStudentId(entity.getStudent().getId());
        dto.setResourceId(entity.getLearningResource().getId());
        dto.setResourceTitle(entity.getLearningResource().getTitle());
        dto.setStatus(entity.getStatus());
        dto.setStartedDate(entity.getStartedDate());
        dto.setCompletedDate(entity.getCompletedDate());
        dto.setUpdatedDate(entity.getUpdatedDate());
        dto.setStudentNotes(entity.getStudentNotes());
        return dto;
    }

    private void syncStudentSkillAssessment(
            Student student,
            SkillCategory category,
            String skillName,
            int level,
            LocalDate today,
            TargetJobRole role,
            double scorePct) {
        StudentSkillAssessment entity = skillAssessmentRepository
                .findByStudentIdAndSkillCategoryAndSkillNameIgnoreCase(student.getId(), category, skillName)
                .orElseGet(() -> {
                    StudentSkillAssessment created = new StudentSkillAssessment();
                    created.setStudent(student);
                    created.setSkillCategory(category);
                    created.setSkillName(skillName);
                    return created;
                });
        entity.setProficiencyLevel(level);
        entity.setLastAssessedDate(today);
        entity.setNotes("Evaluated via " + role.getDisplayName() + " assessment (" + scorePct + "% accuracy)");
        skillAssessmentRepository.save(entity);
    }

    private int mapScorePercentageToLevel(double scorePct) {
        if (scorePct >= 90.0) {
            return 5;
        }
        if (scorePct >= 75.0) {
            return 4;
        }
        if (scorePct >= 50.0) {
            return 3;
        }
        if (scorePct >= 25.0) {
            return 2;
        }
        return 1;
    }

    private String normalizeOption(String option) {
        if (option == null) {
            return null;
        }
        String trimmed = option.trim().toUpperCase();
        return Set.of("A", "B", "C", "D").contains(trimmed) ? trimmed : null;
    }

    private String buildRoleSkillRecommendation(
            String skillName,
            int currentLevel,
            int expectedLevel,
            int gapPoints,
            GapSeverity severity) {
        if (gapPoints <= 0) {
            return String.format("%s meets or exceeds the target benchmark (%d/%d).",
                    skillName, currentLevel, expectedLevel);
        }
        SkillLevelLabel label = mapLevelLabel(currentLevel);
        return String.format(
                "[%s GAP] %s scored at level %d/5 vs expected %d/5. Follow the recommended %s resources and practice topic challenges before retaking.",
                severity, skillName, currentLevel, expectedLevel, label);
    }

    private String buildRoleReadinessExplanation(
            TargetJobRole role,
            int correctCount,
            int totalQuestions,
            int skillCount,
            int strongCount,
            int improvementCount,
            double readinessPct) {
        return String.format(
                "%s assessment: answered %d/%d questions accurately across %d core skills (%d strong, %d needing improvement). Each skill fulfillment = min(100%%, currentLevel / expectedLevel * 100%%), yielding %.2f%% readiness.",
                role.getDisplayName(), correctCount, totalQuestions, skillCount, strongCount, improvementCount, readinessPct);
    }

    private RoleQuestionStudentDto toRoleQuestionStudentDto(RoleAssessmentQuestion q) {
        RoleQuestionStudentDto dto = new RoleQuestionStudentDto();
        dto.setId(q.getId());
        dto.setTargetRole(q.getTargetRole());
        dto.setSkillCategory(q.getSkillCategory());
        dto.setSkillName(q.getSkillName());
        dto.setExpectedLevel(q.getExpectedLevel());
        dto.setQuestionOrder(q.getQuestionOrder());
        dto.setPrompt(q.getPrompt());
        dto.setOptionA(q.getOptionA());
        dto.setOptionB(q.getOptionB());
        dto.setOptionC(q.getOptionC());
        dto.setOptionD(q.getOptionD());
        return dto;
    }

    private RoleGapHistorySummaryDto toRoleHistorySummaryDto(RoleGapAssessment entity) {
        RoleGapHistorySummaryDto dto = new RoleGapHistorySummaryDto();
        dto.setAssessmentId(entity.getId());
        dto.setTargetRole(entity.getTargetRole());
        dto.setTargetRoleLabel(entity.getTargetRoleLabel());
        dto.setOverallReadinessScore(entity.getOverallReadinessScore());
        dto.setCorrectAnswers(entity.getCorrectAnswers());
        dto.setTotalQuestions(entity.getTotalQuestions());
        dto.setStrongAreasSummary(entity.getStrongAreasSummary());
        dto.setImprovementAreasSummary(entity.getImprovementAreasSummary());
        dto.setAssessedAt(entity.getAssessedAt());
        return dto;
    }

    private static class SkillAccumulator {
        final SkillCategory skillCategory;
        final String skillName;
        final int expectedLevel;
        int total = 0;
        int correct = 0;

        SkillAccumulator(SkillCategory skillCategory, String skillName, int expectedLevel) {
            this.skillCategory = skillCategory;
            this.skillName = skillName;
            this.expectedLevel = expectedLevel;
        }
    }

    private record GapResourceTarget(
            SkillCategory skillCategory,
            String skillName,
            int currentLevel,
            int expectedLevel,
            GapSeverity severity,
            boolean mandatory) {
    }
}
