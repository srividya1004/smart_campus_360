package com.smartcampus.service;

import com.smartcampus.dto.DriveSkillRequirementDto;
import com.smartcampus.dto.LearningProgressUpdateDto;
import com.smartcampus.dto.LearningResourceDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.dto.PlacementGapAnalysisDto;
import com.smartcampus.dto.RecommendedResourceDto;
import com.smartcampus.dto.SkillGapItemDto;
import com.smartcampus.dto.StudentResourceProgressDto;
import com.smartcampus.dto.StudentSkillAssessmentDto;
import com.smartcampus.entity.DriveSkillRequirement;
import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.LearningProgressStatus;
import com.smartcampus.entity.LearningResource;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.ResourceCostType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentResourceProgress;
import com.smartcampus.entity.StudentSkillAssessment;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.DriveSkillRequirementRepository;
import com.smartcampus.repository.LearningResourceRepository;
import com.smartcampus.repository.PlacementDriveRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentResourceProgressRepository;
import com.smartcampus.repository.StudentSkillAssessmentRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    public PlacementGapService(
            StudentSkillAssessmentRepository skillAssessmentRepository,
            DriveSkillRequirementRepository driveRequirementRepository,
            LearningResourceRepository learningResourceRepository,
            StudentResourceProgressRepository resourceProgressRepository,
            PlacementDriveRepository driveRepository,
            StudentRepository studentRepository,
            UserRepository userRepository) {
        this.skillAssessmentRepository = skillAssessmentRepository;
        this.driveRequirementRepository = driveRequirementRepository;
        this.learningResourceRepository = learningResourceRepository;
        this.resourceProgressRepository = resourceProgressRepository;
        this.driveRepository = driveRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    // ---- Drives lookup for Gap Analyzer ----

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
        analysis.setRecommendedResources(buildRecommendedResources(gaps, student.getId()));

        return analysis;
    }

    private List<RecommendedResourceDto> buildRecommendedResources(List<SkillGapItemDto> gaps, Long studentId) {
        List<SkillGapItemDto> gappedSkills = gaps.stream()
                .filter(g -> !g.isMet())
                .sorted(Comparator.comparingInt((SkillGapItemDto g) -> severityWeight(g.getSeverity())).reversed()
                        .thenComparing(Comparator.comparing(SkillGapItemDto::isMandatory).reversed()))
                .toList();

        if (gappedSkills.isEmpty()) {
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

        for (SkillGapItemDto gap : gappedSkills) {
            SkillLevelLabel desiredLevel = mapLevelLabel(gap.getCurrentLevel());

            List<LearningResource> candidates = activeResources.stream()
                    .filter(res -> res.getSkillCategory() == gap.getSkillCategory())
                    .sorted(Comparator
                            .comparing((LearningResource r) -> !topicsMatch(r.getSkillTopic(), gap.getSkillName()))
                            .thenComparing((LearningResource r) -> r.getTargetLevel() != desiredLevel)
                            .thenComparing(LearningResource::getTargetLevel)
                            .thenComparing(LearningResource::getTitle))
                    .toList();

            for (LearningResource res : candidates) {
                if (matchedByResourceId.containsKey(res.getId())) {
                    continue;
                }
                // If exact topic matches exist in this category, prefer topic-aligned resources cleanly
                boolean hasExactTopicCandidate = candidates.stream()
                        .anyMatch(c -> topicsMatch(c.getSkillTopic(), gap.getSkillName()));
                if (hasExactTopicCandidate && !topicsMatch(res.getSkillTopic(), gap.getSkillName())) {
                    continue;
                }

                StudentResourceProgress progress = progressByResourceId.get(res.getId());
                RecommendedResourceDto rec = new RecommendedResourceDto();
                rec.setResourceId(res.getId());
                rec.setSkillCategory(res.getSkillCategory());
                rec.setSkillTopic(res.getSkillTopic());
                rec.setTargetSkillName(gap.getSkillName());
                rec.setGapSeverity(gap.getSeverity());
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
                        "Prioritized for %s (%s gap: level %d vs required %d; suited for %s learners)",
                        gap.getSkillName(), gap.getSeverity(), gap.getCurrentLevel(),
                        gap.getRequiredLevel(), desiredLevel));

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
}
