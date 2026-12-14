package com.smartcampus.service;

import com.smartcampus.dto.ChallengeAnswerItemDto;
import com.smartcampus.dto.ChallengeDashboardDto;
import com.smartcampus.dto.ChallengeDetailStudentDto;
import com.smartcampus.dto.ChallengeSubmissionDto;
import com.smartcampus.dto.ChallengeSubmissionResultDto;
import com.smartcampus.dto.LeaderboardEntryDto;
import com.smartcampus.dto.PersonalizedChallengeDto;
import com.smartcampus.dto.PlacementGapAnalysisDto;
import com.smartcampus.dto.SkillGapItemDto;
import com.smartcampus.dto.StudentBadgeDto;
import com.smartcampus.entity.ChallengeAttempt;
import com.smartcampus.entity.ChallengeQuestion;
import com.smartcampus.entity.ChallengeType;
import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillChallenge;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentBadge;
import com.smartcampus.entity.User;
import com.smartcampus.repository.ChallengeAttemptAnswerRepository;
import com.smartcampus.repository.ChallengeAttemptRepository;
import com.smartcampus.repository.ChallengeQuestionRepository;
import com.smartcampus.repository.RoleGapAssessmentRepository;
import com.smartcampus.repository.SkillChallengeRepository;
import com.smartcampus.repository.StudentBadgeRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSkillAssessmentRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChallengeServiceTest {

    @Mock
    private SkillChallengeRepository challengeRepository;

    @Mock
    private ChallengeQuestionRepository questionRepository;

    @Mock
    private ChallengeAttemptRepository attemptRepository;

    @Mock
    private ChallengeAttemptAnswerRepository attemptAnswerRepository;

    @Mock
    private StudentBadgeRepository badgeRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentSkillAssessmentRepository skillAssessmentRepository;

    @Mock
    private RoleGapAssessmentRepository roleGapAssessmentRepository;

    @Mock
    private PlacementGapService placementGapService;

    @InjectMocks
    private ChallengeService challengeService;

    @Test
    void openingChallengeDoesNotExposeAnswersOrAwardXp() {
        SkillChallenge challenge = buildChallenge(
                1L, "Java Quiz", ChallengeType.QUIZ, SkillCategory.PROGRAMMING_LANGUAGES, "Java",
                SkillLevelLabel.BEGINNER, 40, false);
        ChallengeQuestion q = buildMcq(10L, challenge, "B", 10);

        when(challengeRepository.findById(1L)).thenReturn(Optional.of(challenge));
        when(questionRepository.findByChallengeIdOrderByQuestionOrderAscIdAsc(1L)).thenReturn(List.of(q));
        when(questionRepository.countByChallengeId(1L)).thenReturn(1L);

        ChallengeDetailStudentDto detail = challengeService.getChallengeForPlay(1L, auth("student1", "ROLE_STUDENT"));

        assertThat(detail.getChallenge().getTitle()).isEqualTo("Java Quiz");
        assertThat(detail.getQuestions()).hasSize(1);
        assertThat(detail.getQuestions().get(0).getAnswerMode()).isEqualTo("MCQ");
        verifyNoInteractions(attemptRepository, badgeRepository);
    }

    @Test
    void submitGradesQuizAndCodingAnswerNormalizationAndPreventsXpFarming() {
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "Aarav Sharma", "student1@campus.edu");

        SkillChallenge challenge = buildChallenge(
                1L, "Java & Coding Mixed", ChallengeType.CODING_EXERCISE, SkillCategory.PROGRAMMING_LANGUAGES, "Java",
                SkillLevelLabel.INTERMEDIATE, 40, true);
        ChallengeQuestion q1 = buildMcq(10L, challenge, "B", 10);
        ChallengeQuestion q2 = buildCoding(11L, challenge, "true-false", 10);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(challengeRepository.findById(1L)).thenReturn(Optional.of(challenge));
        when(questionRepository.findByChallengeIdOrderByQuestionOrderAscIdAsc(1L)).thenReturn(List.of(q1, q2));
        when(attemptRepository.save(any(ChallengeAttempt.class))).thenAnswer(inv -> {
            ChallengeAttempt a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 100L);
            return a;
        });
        when(badgeRepository.save(any(StudentBadge.class))).thenAnswer(inv -> inv.getArgument(0));

        // Attempt 1: 1/2 correct (50% accuracy => 20 of 40 XP)
        ChallengeSubmissionDto halfSubmission = new ChallengeSubmissionDto();
        halfSubmission.setAnswers(List.of(mcqAns(10L, "B"), textAns(11L, "wrong-output")));
        when(attemptRepository.findByStudentIdAndChallengeIdOrderBySubmittedAtDescIdDesc(5L, 1L)).thenReturn(List.of());
        when(attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(5L)).thenReturn(List.of());

        ChallengeSubmissionResultDto firstResult =
                challengeService.submitChallenge(1L, halfSubmission, auth("student1", "ROLE_STUDENT"));
        assertThat(firstResult.getAccuracyPercentage()).isEqualTo(50.0);
        assertThat(firstResult.getXpAwarded()).isEqualTo(20);
        assertThat(firstResult.getNewlyUnlockedBadges())
                .extracting(StudentBadgeDto::getBadgeCode)
                .contains("FIRST_STEP");

        // Attempt 2: repeated same 50% score => 0 additional XP (XP farming blocked)
        ChallengeAttempt prior20 = buildAttempt(100L, student, challenge, 50.0, 20, false);
        when(attemptRepository.findByStudentIdAndChallengeIdOrderBySubmittedAtDescIdDesc(5L, 1L))
                .thenReturn(List.of(prior20));
        when(attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(5L)).thenReturn(List.of(prior20));

        ChallengeSubmissionResultDto repeatResult =
                challengeService.submitChallenge(1L, halfSubmission, auth("student1", "ROLE_STUDENT"));
        assertThat(repeatResult.getXpAwarded()).isEqualTo(0);

        // Attempt 3: genuine improvement to 100% with normalized spacing/case => earns remaining 20 XP + PRECISION_MASTER + DAILY_CHAMPION
        ChallengeSubmissionDto fullSubmission = new ChallengeSubmissionDto();
        fullSubmission.setAnswers(List.of(mcqAns(10L, "b"), textAns(11L, "  TRUE-FALSE  ")));
        ChallengeSubmissionResultDto improvedResult =
                challengeService.submitChallenge(1L, fullSubmission, auth("student1", "ROLE_STUDENT"));
        assertThat(improvedResult.getAccuracyPercentage()).isEqualTo(100.0);
        assertThat(improvedResult.getXpAwarded()).isEqualTo(20);
        assertThat(improvedResult.getTotalXpEarnedForChallenge()).isEqualTo(40);
        assertThat(improvedResult.isPassed()).isTrue();
        assertThat(improvedResult.getReassessmentSuggestion()).contains("Gap Analyzer");
        assertThat(improvedResult.getNewlyUnlockedBadges())
                .extracting(StudentBadgeDto::getBadgeCode)
                .contains("PRECISION_MASTER", "DAILY_CHAMPION");
    }

    @Test
    void recommendsPersonalizedChallengesBasedOnPlacementGapAnalyzer() {
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "Aarav Sharma", "student1@campus.edu");

        SkillChallenge javaBeginner = buildChallenge(
                1L, "Java Basics", ChallengeType.QUIZ, SkillCategory.PROGRAMMING_LANGUAGES, "Java",
                SkillLevelLabel.BEGINNER, 30, false);
        SkillChallenge sqlPractice = buildChallenge(
                2L, "SQL Query Practice", ChallengeType.CODING_EXERCISE, SkillCategory.DATABASE_SKILLS, "SQL",
                SkillLevelLabel.BEGINNER, 50, false);

        SkillGapItemDto highSqlGap = new SkillGapItemDto();
        highSqlGap.setSkillCategory(SkillCategory.DATABASE_SKILLS);
        highSqlGap.setSkillName("SQL");
        highSqlGap.setSeverity(GapSeverity.HIGH);
        highSqlGap.setMet(false);

        PlacementGapAnalysisDto gapAnalysis = new PlacementGapAnalysisDto();
        gapAnalysis.setRequirementsAvailable(true);
        gapAnalysis.setSkillGaps(List.of(highSqlGap));

        Authentication studentAuth = auth("student1", "ROLE_STUDENT");
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(challengeRepository.findByActiveTrueOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc())
                .thenReturn(List.of(javaBeginner, sqlPractice));
        when(attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(5L)).thenReturn(List.of());
        when(skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(5L)).thenReturn(List.of());
        when(placementGapService.analyzeDriveGap(20L, studentAuth)).thenReturn(gapAnalysis);

        List<PersonalizedChallengeDto> recommendations =
                challengeService.getPersonalizedChallenges(20L, studentAuth);

        assertThat(recommendations).hasSize(2);
        assertThat(recommendations.get(0).getChallenge().getSkillTopic()).isEqualTo("SQL");
        assertThat(recommendations.get(0).getRecommendationReason()).contains("HIGH skill gap in SQL");
    }

    @Test
    void dashboardTracksStrengthsWeakTopicsAndPrivacySafeLeaderboard() {
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        Student s1 = buildStudent(5L, "CS2024001", "Aarav Sharma", "student1@campus.edu");
        Student s2 = buildStudent(6L, "CS2024002", "Neha Verma", "student2@campus.edu");

        SkillChallenge chJava = buildChallenge(
                1L, "Java Quiz", ChallengeType.QUIZ, SkillCategory.PROGRAMMING_LANGUAGES, "Java",
                SkillLevelLabel.BEGINNER, 40, true);
        SkillChallenge chSql = buildChallenge(
                2L, "SQL Exercise", ChallengeType.CODING_EXERCISE, SkillCategory.DATABASE_SKILLS, "SQL",
                SkillLevelLabel.INTERMEDIATE, 50, false);

        ChallengeAttempt strongJava = buildAttempt(10L, s1, chJava, 90.0, 36, true);
        ChallengeAttempt weakSql = buildAttempt(11L, s1, chSql, 40.0, 20, false);
        ChallengeAttempt s2Attempt = buildAttempt(12L, s2, chJava, 100.0, 40, true);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(s1));
        when(attemptRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(5L)).thenReturn(List.of(strongJava, weakSql));
        when(badgeRepository.findByStudentIdOrderByEarnedDateDescIdDesc(5L)).thenReturn(List.of());
        when(challengeRepository.findByActiveTrueOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc())
                .thenReturn(List.of(chJava, chSql));

        ChallengeDashboardDto dashboard = challengeService.getMyDashboard(auth("student1", "ROLE_STUDENT"));
        assertThat(dashboard.getTotalXp()).isEqualTo(56);
        assertThat(dashboard.getPassedChallengesCount()).isEqualTo(1);
        assertThat(dashboard.getStrengths()).containsExactly("Java (90.0%)");
        assertThat(dashboard.getWeakTopics()).containsExactly("SQL (40.0%)");

        when(attemptRepository.findAllByOrderBySubmittedAtDescIdDesc()).thenReturn(List.of(strongJava, weakSql, s2Attempt));
        when(badgeRepository.findAllByOrderByIdDesc()).thenReturn(List.of());
        List<LeaderboardEntryDto> leaderboard = challengeService.getLeaderboard();

        assertThat(leaderboard).hasSize(2);
        assertThat(leaderboard.get(0).getDisplayName()).isEqualTo("Aarav S. (CS2024001)");
        assertThat(leaderboard.get(0).getTotalXp()).isEqualTo(56);
        assertThat(leaderboard.get(1).getDisplayName()).isEqualTo("Neha V. (CS2024002)");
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

    private Student buildStudent(Long id, String roll, String name, String email) {
        Student s = new Student();
        ReflectionTestUtils.setField(s, "id", id);
        s.setRollNumber(roll);
        s.setName(name);
        s.setEmail(email);
        return s;
    }

    private SkillChallenge buildChallenge(
            Long id, String title, ChallengeType type, SkillCategory cat, String topic,
            SkillLevelLabel diff, int xp, boolean daily) {
        SkillChallenge c = new SkillChallenge();
        ReflectionTestUtils.setField(c, "id", id);
        c.setTitle(title);
        c.setDescription("Description");
        c.setChallengeType(type);
        c.setSkillCategory(cat);
        c.setSkillTopic(topic);
        c.setDifficulty(diff);
        c.setXpReward(xp);
        c.setDailyChallenge(daily);
        c.setActive(true);
        c.setCreatedDate(LocalDate.now());
        return c;
    }

    private ChallengeQuestion buildMcq(Long id, SkillChallenge ch, String correctOpt, int pts) {
        ChallengeQuestion q = new ChallengeQuestion();
        ReflectionTestUtils.setField(q, "id", id);
        q.setChallenge(ch);
        q.setQuestionOrder(1);
        q.setPrompt("MCQ Question");
        q.setOptionA("A");
        q.setOptionB("B");
        q.setOptionC("C");
        q.setOptionD("D");
        q.setCorrectOption(correctOpt);
        q.setExplanation("Explanation");
        q.setPoints(pts);
        return q;
    }

    private ChallengeQuestion buildCoding(Long id, SkillChallenge ch, String expectedText, int pts) {
        ChallengeQuestion q = new ChallengeQuestion();
        ReflectionTestUtils.setField(q, "id", id);
        q.setChallenge(ch);
        q.setQuestionOrder(2);
        q.setPrompt("Predict Output");
        q.setExpectedTextAnswer(expectedText);
        q.setExplanation("Explanation");
        q.setPoints(pts);
        return q;
    }

    private ChallengeAttempt buildAttempt(
            Long id, Student student, SkillChallenge ch, double accuracy, int xp, boolean passed) {
        ChallengeAttempt a = new ChallengeAttempt();
        ReflectionTestUtils.setField(a, "id", id);
        a.setStudent(student);
        a.setChallenge(ch);
        a.setSubmittedDate(LocalDate.now());
        a.setSubmittedAt(Instant.now());
        a.setScoreEarned((int) accuracy);
        a.setMaxScore(100);
        a.setCorrectCount(passed ? 1 : 0);
        a.setTotalQuestions(1);
        a.setAccuracyPercentage(accuracy);
        a.setXpAwarded(xp);
        a.setPassed(passed);
        return a;
    }

    private ChallengeAnswerItemDto mcqAns(Long qId, String opt) {
        ChallengeAnswerItemDto item = new ChallengeAnswerItemDto();
        item.setQuestionId(qId);
        item.setSelectedOption(opt);
        return item;
    }

    private ChallengeAnswerItemDto textAns(Long qId, String text) {
        ChallengeAnswerItemDto item = new ChallengeAnswerItemDto();
        item.setQuestionId(qId);
        item.setTextAnswer(text);
        return item;
    }
}
