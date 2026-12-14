package com.smartcampus.service;

import com.smartcampus.dto.DriveSkillRequirementDto;
import com.smartcampus.dto.LearningProgressUpdateDto;
import com.smartcampus.dto.PlacementGapAnalysisDto;
import com.smartcampus.dto.RecommendedResourceDto;
import com.smartcampus.dto.StudentResourceProgressDto;
import com.smartcampus.dto.StudentSkillAssessmentDto;
import com.smartcampus.entity.DriveSkillRequirement;
import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.LearningProgressStatus;
import com.smartcampus.entity.LearningResource;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.ResourceCostType;
import com.smartcampus.entity.ResourceType;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentResourceProgress;
import com.smartcampus.entity.StudentSkillAssessment;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlacementGapServiceTest {

    @Mock
    private StudentSkillAssessmentRepository skillAssessmentRepository;

    @Mock
    private DriveSkillRequirementRepository driveRequirementRepository;

    @Mock
    private LearningResourceRepository learningResourceRepository;

    @Mock
    private StudentResourceProgressRepository resourceProgressRepository;

    @Mock
    private PlacementDriveRepository driveRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleAssessmentQuestionRepository roleQuestionRepository;

    @Mock
    private RoleGapAssessmentRepository roleAssessmentRepository;

    @Mock
    private RoleGapAssessmentAnswerRepository roleAnswerRepository;

    @InjectMocks
    private PlacementGapService placementGapService;

    @Test
    void studentCanCreateUpdateDeleteOwnSkillAndIsolatesFromOtherStudents() {
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        Student ownStudent = buildStudent(5L, "CS2024001", "student1@campus.edu");
        Student otherStudent = buildStudent(6L, "CS2024002", "student2@campus.edu");

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(ownStudent));

        StudentSkillAssessmentDto req = new StudentSkillAssessmentDto();
        req.setSkillCategory(SkillCategory.PROGRAMMING_LANGUAGES);
        req.setSkillName("Java");
        req.setProficiencyLevel(3);

        when(skillAssessmentRepository.existsByStudentIdAndSkillCategoryAndSkillNameIgnoreCase(
                5L, SkillCategory.PROGRAMMING_LANGUAGES, "Java")).thenReturn(false);
        when(skillAssessmentRepository.save(any(StudentSkillAssessment.class))).thenAnswer(inv -> {
            StudentSkillAssessment saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        StudentSkillAssessmentDto created = placementGapService.createMySkill(req, auth("student1", "ROLE_STUDENT"));
        assertThat(created.getId()).isEqualTo(10L);
        assertThat(created.getProficiencyLabel()).isEqualTo(SkillLevelLabel.INTERMEDIATE);

        // Duplicate skill check
        when(skillAssessmentRepository.existsByStudentIdAndSkillCategoryAndSkillNameIgnoreCase(
                5L, SkillCategory.PROGRAMMING_LANGUAGES, "Java")).thenReturn(true);
        assertThatThrownBy(() -> placementGapService.createMySkill(req, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(ConflictException.class);

        // Invalid proficiency level
        StudentSkillAssessmentDto invalidLevel = new StudentSkillAssessmentDto();
        invalidLevel.setSkillCategory(SkillCategory.DATABASE_SKILLS);
        invalidLevel.setSkillName("SQL");
        invalidLevel.setProficiencyLevel(6);
        assertThatThrownBy(() -> placementGapService.createMySkill(invalidLevel, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(BadRequestException.class);

        // Isolation against modifying another student's assessment
        StudentSkillAssessment otherAssessment = new StudentSkillAssessment();
        ReflectionTestUtils.setField(otherAssessment, "id", 99L);
        otherAssessment.setStudent(otherStudent);
        when(skillAssessmentRepository.findWithStudentById(99L)).thenReturn(Optional.of(otherAssessment));

        assertThatThrownBy(() -> placementGapService.updateMySkill(99L, req, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminOrFacultyCanManageDriveRequirementsWithDuplicateAndRangeValidation() {
        PlacementDrive drive = buildDrive(20L, "Vertex Systems", "Backend Engineer");
        when(driveRepository.findWithCompanyById(20L)).thenReturn(Optional.of(drive));

        DriveSkillRequirementDto req = new DriveSkillRequirementDto();
        req.setSkillCategory(SkillCategory.DATABASE_SKILLS);
        req.setSkillName("SQL");
        req.setRequiredLevel(4);
        req.setMandatory(true);

        when(driveRequirementRepository.existsByPlacementDriveIdAndSkillCategoryAndSkillNameIgnoreCase(
                20L, SkillCategory.DATABASE_SKILLS, "SQL")).thenReturn(false);
        when(driveRequirementRepository.save(any(DriveSkillRequirement.class))).thenAnswer(inv -> {
            DriveSkillRequirement saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 30L);
            return saved;
        });

        DriveSkillRequirementDto created =
                placementGapService.addDriveRequirement(20L, req, auth("faculty1", "ROLE_FACULTY"));
        assertThat(created.getId()).isEqualTo(30L);
        assertThat(created.getUpdatedBy()).isEqualTo("faculty1");

        req.setRequiredLevel(0);
        assertThatThrownBy(() -> placementGapService.addDriveRequirement(20L, req, auth("faculty1", "ROLE_FACULTY")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void analyzesGapsSeverityReadinessPercentageAndPersonalizedLevelMatchedResources() {
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "student1@campus.edu");
        PlacementDrive drive = buildDrive(20L, "Vertex Systems", "Full Stack Engineer");

        // Drive requires: Java (lvl 4), SQL (lvl 4), Communication (lvl 2)
        DriveSkillRequirement reqJava = buildRequirement(1L, drive, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, true);
        DriveSkillRequirement reqSql = buildRequirement(2L, drive, SkillCategory.DATABASE_SKILLS, "SQL", 4, true);
        DriveSkillRequirement reqComm = buildRequirement(3L, drive, SkillCategory.COMMUNICATION, "Communication", 2, false);

        // Student assessed: Java = 4 (met -> 100%), SQL = 1 (gap 3 -> HIGH -> 25%), Communication = unassessed (0 -> MEDIUM gap -> 0%)
        // Readiness = (100 + 25 + 0) / 3 = 41.67%
        StudentSkillAssessment javaSkill = buildSkill(11L, student, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4);
        StudentSkillAssessment sqlSkill = buildSkill(12L, student, SkillCategory.DATABASE_SKILLS, "SQL", 1);

        LearningResource sqlBeginner = buildResource(
                101L, SkillCategory.DATABASE_SKILLS, "SQL", "SQLBolt", SkillLevelLabel.BEGINNER, ResourceCostType.FREE);
        LearningResource sqlIntermediate = buildResource(
                102L, SkillCategory.DATABASE_SKILLS, "SQL", "MySQL Tutorial", SkillLevelLabel.INTERMEDIATE, ResourceCostType.FREE);
        LearningResource commBeginner = buildResource(
                103L, SkillCategory.COMMUNICATION, "Communication", "MIT OCW Technical Comm", SkillLevelLabel.BEGINNER, ResourceCostType.FREE);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(driveRepository.findWithCompanyById(20L)).thenReturn(Optional.of(drive));
        when(driveRequirementRepository.findByPlacementDriveIdOrderBySkillCategoryAscSkillNameAsc(20L))
                .thenReturn(List.of(reqJava, reqSql, reqComm));
        when(skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(5L))
                .thenReturn(List.of(javaSkill, sqlSkill));
        when(learningResourceRepository.findByActiveTrueOrderBySkillCategoryAscTargetLevelAscTitleAsc())
                .thenReturn(List.of(sqlBeginner, sqlIntermediate, commBeginner));
        when(resourceProgressRepository.findByStudentIdOrderByUpdatedDateDescIdDesc(5L))
                .thenReturn(List.of());

        PlacementGapAnalysisDto analysis =
                placementGapService.analyzeDriveGap(20L, auth("student1", "ROLE_STUDENT"));

        assertThat(analysis.isRequirementsAvailable()).isTrue();
        assertThat(analysis.getTotalRequiredSkills()).isEqualTo(3);
        assertThat(analysis.getMetSkillsCount()).isEqualTo(1);
        assertThat(analysis.getGapSkillsCount()).isEqualTo(2);
        assertThat(analysis.getMissingSkillsCount()).isEqualTo(1);
        assertThat(analysis.getReadinessPercentage()).isEqualTo(41.67);
        assertThat(analysis.getMissingSkills()).containsExactly("Communication (COMMUNICATION)");

        // Recommended resources prioritize HIGH gap (SQL) with BEGINNER level matched first
        List<RecommendedResourceDto> recs = analysis.getRecommendedResources();
        assertThat(recs).isNotEmpty();
        assertThat(recs.get(0).getTargetSkillName()).isEqualTo("SQL");
        assertThat(recs.get(0).getGapSeverity()).isEqualTo(GapSeverity.HIGH);
        assertThat(recs.get(0).getTargetLevel()).isEqualTo(SkillLevelLabel.BEGINNER);
    }

    @Test
    void completingLearningResourceTracksProgressSeparatelyAndReassessmentRecalculatesReadiness() {
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "student1@campus.edu");
        PlacementDrive drive = buildDrive(20L, "Vertex Systems", "Backend Engineer");

        DriveSkillRequirement reqSql = buildRequirement(2L, drive, SkillCategory.DATABASE_SKILLS, "SQL", 4, true);
        StudentSkillAssessment sqlSkill = buildSkill(12L, student, SkillCategory.DATABASE_SKILLS, "SQL", 2);
        LearningResource sqlRes = buildResource(
                101L, SkillCategory.DATABASE_SKILLS, "SQL", "SQLBolt", SkillLevelLabel.BEGINNER, ResourceCostType.FREE);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(learningResourceRepository.findById(101L)).thenReturn(Optional.of(sqlRes));
        when(resourceProgressRepository.findByStudentIdAndLearningResourceId(5L, 101L)).thenReturn(Optional.empty());
        when(resourceProgressRepository.save(any(StudentResourceProgress.class))).thenAnswer(inv -> {
            StudentResourceProgress p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 50L);
            return p;
        });

        LearningProgressUpdateDto progressUpdate = new LearningProgressUpdateDto();
        progressUpdate.setStatus(LearningProgressStatus.COMPLETED);
        progressUpdate.setStudentNotes("Finished all JOIN modules");

        StudentResourceProgressDto savedProgress =
                placementGapService.updateMyProgress(101L, progressUpdate, auth("student1", "ROLE_STUDENT"));
        assertThat(savedProgress.getStatus()).isEqualTo(LearningProgressStatus.COMPLETED);
        assertThat(savedProgress.getCompletedDate()).isNotNull();

        // Skill remains unchanged (2/4 = 50%) until student explicitly reassesses
        assertThat(sqlSkill.getProficiencyLevel()).isEqualTo(2);

        // Now student reassesses SQL from 2 -> 4
        when(skillAssessmentRepository.findWithStudentById(12L)).thenReturn(Optional.of(sqlSkill));
        when(skillAssessmentRepository.existsByStudentIdAndSkillCategoryAndSkillNameIgnoreCaseAndIdNot(
                5L, SkillCategory.DATABASE_SKILLS, "SQL", 12L)).thenReturn(false);
        when(skillAssessmentRepository.save(sqlSkill)).thenReturn(sqlSkill);

        StudentSkillAssessmentDto reassess = new StudentSkillAssessmentDto();
        reassess.setSkillCategory(SkillCategory.DATABASE_SKILLS);
        reassess.setSkillName("SQL");
        reassess.setProficiencyLevel(4);
        placementGapService.updateMySkill(12L, reassess, auth("student1", "ROLE_STUDENT"));

        when(driveRepository.findWithCompanyById(20L)).thenReturn(Optional.of(drive));
        when(driveRequirementRepository.findByPlacementDriveIdOrderBySkillCategoryAscSkillNameAsc(20L))
                .thenReturn(List.of(reqSql));
        when(skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(5L))
                .thenReturn(List.of(sqlSkill));

        PlacementGapAnalysisDto afterReassess =
                placementGapService.analyzeDriveGap(20L, auth("student1", "ROLE_STUDENT"));
        assertThat(afterReassess.getReadinessPercentage()).isEqualTo(100.0);
        assertThat(afterReassess.getMetSkillsCount()).isEqualTo(1);
    }

    @Test
    void handlesDriveWithoutDefinedSkillRequirementsCleanly() {
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "student1@campus.edu");
        PlacementDrive drive = buildDrive(25L, "Nova Corp", "Analyst");

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(driveRepository.findWithCompanyById(25L)).thenReturn(Optional.of(drive));
        when(driveRequirementRepository.findByPlacementDriveIdOrderBySkillCategoryAscSkillNameAsc(25L))
                .thenReturn(List.of());
        when(skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(5L))
                .thenReturn(List.of());

        PlacementGapAnalysisDto analysis =
                placementGapService.analyzeDriveGap(25L, auth("student1", "ROLE_STUDENT"));

        assertThat(analysis.isRequirementsAvailable()).isFalse();
        assertThat(analysis.getReadinessPercentage()).isNull();
        assertThat(analysis.getSkillGaps()).isEmpty();
    }

    private Authentication auth(String username, String role) {
        return new UsernamePasswordAuthenticationToken(
                username, "password", List.of(new SimpleGrantedAuthority(role)));
    }

    private User buildUser(String username, String email, Role role) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setRole(role);
        return u;
    }

    private Student buildStudent(Long id, String roll, String email) {
        Student s = new Student();
        ReflectionTestUtils.setField(s, "id", id);
        s.setRollNumber(roll);
        s.setName("Student " + roll);
        s.setEmail(email);
        return s;
    }

    private PlacementDrive buildDrive(Long id, String companyName, String jobRole) {
        PlacementCompany c = new PlacementCompany();
        c.setCompanyName(companyName);
        PlacementDrive d = new PlacementDrive();
        ReflectionTestUtils.setField(d, "id", id);
        d.setCompany(c);
        d.setJobRole(jobRole);
        return d;
    }

    private DriveSkillRequirement buildRequirement(
            Long id, PlacementDrive drive, SkillCategory cat, String skill, int level, boolean mandatory) {
        DriveSkillRequirement r = new DriveSkillRequirement();
        ReflectionTestUtils.setField(r, "id", id);
        r.setPlacementDrive(drive);
        r.setSkillCategory(cat);
        r.setSkillName(skill);
        r.setRequiredLevel(level);
        r.setMandatory(mandatory);
        return r;
    }

    private StudentSkillAssessment buildSkill(
            Long id, Student student, SkillCategory cat, String skill, int level) {
        StudentSkillAssessment a = new StudentSkillAssessment();
        ReflectionTestUtils.setField(a, "id", id);
        a.setStudent(student);
        a.setSkillCategory(cat);
        a.setSkillName(skill);
        a.setProficiencyLevel(level);
        a.setLastAssessedDate(LocalDate.now());
        return a;
    }

    private LearningResource buildResource(
            Long id, SkillCategory cat, String topic, String title, SkillLevelLabel level, ResourceCostType cost) {
        LearningResource r = new LearningResource();
        ReflectionTestUtils.setField(r, "id", id);
        r.setSkillCategory(cat);
        r.setSkillTopic(topic);
        r.setTitle(title);
        r.setPlatform("Platform");
        r.setDescription("Verified resource");
        r.setResourceType(ResourceType.TUTORIAL);
        r.setTargetLevel(level);
        r.setUrl("https://example.org/" + id);
        r.setCostType(cost);
        r.setActive(true);
        return r;
    }
}
