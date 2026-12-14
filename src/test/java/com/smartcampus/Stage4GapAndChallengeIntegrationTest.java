package com.smartcampus;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.RoleAssessmentQuestion;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TargetJobRole;
import com.smartcampus.entity.User;
import com.smartcampus.repository.ChallengeAttemptAnswerRepository;
import com.smartcampus.repository.ChallengeAttemptRepository;
import com.smartcampus.repository.RoleAssessmentQuestionRepository;
import com.smartcampus.repository.RoleGapAssessmentAnswerRepository;
import com.smartcampus.repository.RoleGapAssessmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSkillAssessmentRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage4GapAndChallengeIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private RoleAssessmentQuestionRepository roleQuestionRepository;

    @Autowired
    private RoleGapAssessmentRepository roleAssessmentRepository;

    @Autowired
    private RoleGapAssessmentAnswerRepository roleAnswerRepository;

    @Autowired
    private StudentSkillAssessmentRepository skillAssessmentRepository;

    @Autowired
    private ChallengeAttemptRepository challengeAttemptRepository;

    @Autowired
    private ChallengeAttemptAnswerRepository challengeAttemptAnswerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void supportsAllSevenTargetRolesWithSafeQuestionsAndNoAnswerLeakage() throws Exception {
        User studentUser = createUser("stg4_stu_roles", "TestPass@123", Role.STUDENT, "CSE", "stg4_roles@test.local");
        createStudent(studentUser, "S4-RL-001", "Role Tester", "CSE", 6);
        MockHttpSession session = loginAndGetSession("stg4_stu_roles", "TestPass@123", "STUDENT");

        mockMvc.perform(get("/api/placement-gap/roles").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)));

        for (TargetJobRole role : TargetJobRole.values()) {
            MvcResult res = mockMvc.perform(get("/api/placement-gap/roles/" + role.name() + "/questions").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(12)))
                    .andReturn();
            String body = res.getResponse().getContentAsString();
            JsonNode qArray = objectMapper.readTree(body);
            for (JsonNode qNode : qArray) {
                assertThat(qNode.has("correctOption")).isFalse();
                assertThat(qNode.has("explanation")).isFalse();
            }
        }
    }

    @Test
    void roleAssessmentEvaluatesBackendAnswersSavesHistoryEnforcesOwnershipAndMatchesResources() throws Exception {
        User stuAUser = createUser("stg4_stu_a", "TestPass@123", Role.STUDENT, "CSE", "stg4_a@test.local");
        User stuBUser = createUser("stg4_stu_b", "TestPass@123", Role.STUDENT, "CSE", "stg4_b@test.local");
        User facUser = createUser("stg4_fac", "TestPass@123", Role.FACULTY, "CSE", "stg4_fac@test.local");
        Student stuA = createStudent(stuAUser, "S4-GAP-001", "Ananya Rao", "CSE", 6);
        createStudent(stuBUser, "S4-GAP-002", "Vikram Patel", "CSE", 6);

        MockHttpSession sessionA = loginAndGetSession("stg4_stu_a", "TestPass@123", "STUDENT");
        MockHttpSession sessionB = loginAndGetSession("stg4_stu_b", "TestPass@123", "STUDENT");
        MockHttpSession facSession = loginAndGetSession(facUser.getUsername(), "TestPass@123", "FACULTY");

        List<RoleAssessmentQuestion> javaQuestions =
                roleQuestionRepository.findByTargetRoleAndActiveTrueOrderByQuestionOrderAscIdAsc(TargetJobRole.JAVA_DEVELOPER);
        assertThat(javaQuestions).hasSize(12);

        // Answer Java questions 100% right (strong), SQL 1/3 right (level 2 vs expected 4 -> MEDIUM gap), others mixed
        int sqlSeen = 0;
        List<Map<String, Object>> answerPayload = new ArrayList<>();
        for (RoleAssessmentQuestion q : javaQuestions) {
            String pick;
            if ("Java".equals(q.getSkillName()) || "Aptitude".equals(q.getSkillName())) {
                pick = q.getCorrectOption();
            } else if ("SQL".equals(q.getSkillName())) {
                sqlSeen++;
                pick = sqlSeen == 1 ? q.getCorrectOption() : wrongOption(q.getCorrectOption());
            } else {
                pick = wrongOption(q.getCorrectOption());
            }
            Map<String, Object> item = new HashMap<>();
            item.put("questionId", q.getId());
            item.put("selectedOption", pick);
            answerPayload.add(item);
        }

        // Faculty forbidden from submitting role assessment
        mockMvc.perform(post("/api/placement-gap/roles/JAVA_DEVELOPER/assess")
                        .session(facSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("answers", answerPayload))))
                .andExpect(status().isForbidden());

        // Student A submits assessment
        MvcResult submitRes = mockMvc.perform(post("/api/placement-gap/roles/JAVA_DEVELOPER/assess")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("answers", answerPayload))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetRole").value("JAVA_DEVELOPER"))
                .andExpect(jsonPath("$.targetRoleLabel").value("Java Developer"))
                .andExpect(jsonPath("$.totalQuestions").value(12))
                .andExpect(jsonPath("$.correctAnswers").value(6))
                .andExpect(jsonPath("$.strongAreas", hasSize(2)))
                .andExpect(jsonPath("$.improvementAreas", hasSize(3)))
                .andExpect(jsonPath("$.recommendedResources", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.answerFeedback", hasSize(12)))
                .andReturn();

        JsonNode resultJson = objectMapper.readTree(submitRes.getResponse().getContentAsString());
        long assessmentId = resultJson.get("assessmentId").asLong();
        assertThat(resultJson.get("overallReadinessScore").asDouble()).isBetween(40.0, 90.0);

        // Verified external learning resource links included for SQL / Web Development / Technical Interview gaps
        boolean hasSqlResource = false;
        for (JsonNode r : resultJson.get("recommendedResources")) {
            assertThat(r.get("url").asText()).startsWith("https://");
            if ("SQL".equalsIgnoreCase(r.get("skillTopic").asText())) {
                hasSqlResource = true;
            }
        }
        assertThat(hasSqlResource).isTrue();

        // Persisted in MySQL tables and synced to StudentSkillAssessment
        assertThat(roleAssessmentRepository.findWithStudentById(assessmentId)).isPresent();
        assertThat(roleAnswerRepository.findByAssessmentIdOrderByIdAsc(assessmentId)).hasSize(12);
        assertThat(skillAssessmentRepository.findByStudentIdOrderBySkillCategoryAscSkillNameAsc(stuA.getId())).hasSize(5);

        // Student A views own history & saved assessment report; Student B gets empty history and 403 on Student A's report
        mockMvc.perform(get("/api/placement-gap/assessments/me").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].assessmentId").value(assessmentId));

        mockMvc.perform(get("/api/placement-gap/assessments/" + assessmentId).session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentId").value(assessmentId));

        mockMvc.perform(get("/api/placement-gap/assessments/me").session(sessionB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/placement-gap/assessments/" + assessmentId).session(sessionB))
                .andExpect(status().isForbidden());

        // Reject invalid payloads (question from wrong role / invalid option)
        List<RoleAssessmentQuestion> pythonQuestions =
                roleQuestionRepository.findByTargetRoleAndActiveTrueOrderByQuestionOrderAscIdAsc(TargetJobRole.PYTHON_DEVELOPER);
        mockMvc.perform(post("/api/placement-gap/roles/JAVA_DEVELOPER/assess")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":" + pythonQuestions.get(0).getId() + ",\"selectedOption\":\"A\"}]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/placement-gap/roles/JAVA_DEVELOPER/assess")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":" + javaQuestions.get(0).getId() + ",\"selectedOption\":\"Z\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void challengeTopicsPersistAnswersPreventDuplicateXpAndEnforceAttemptOwnership() throws Exception {
        User stuAUser = createUser("stg4_ch_a", "TestPass@123", Role.STUDENT, "CSE", "stg4_ch_a@test.local");
        User stuBUser = createUser("stg4_ch_b", "TestPass@123", Role.STUDENT, "CSE", "stg4_ch_b@test.local");
        createStudent(stuAUser, "S4-CH-001", "Rohan Verma", "CSE", 6);
        createStudent(stuBUser, "S4-CH-002", "Neha Nair", "CSE", 6);

        MockHttpSession sessionA = loginAndGetSession("stg4_ch_a", "TestPass@123", "STUDENT");
        MockHttpSession sessionB = loginAndGetSession("stg4_ch_b", "TestPass@123", "STUDENT");

        // Topics endpoint organizes genuine active challenges by topic
        MvcResult topicsRes = mockMvc.perform(get("/api/challenges/topics").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))))
                .andReturn();
        JsonNode topicsJson = objectMapper.readTree(topicsRes.getResponse().getContentAsString());

        long javaQuizId = -1;
        for (JsonNode topic : topicsJson) {
            if ("Java".equalsIgnoreCase(topic.get("topic").asText())) {
                for (JsonNode ch : topic.get("challenges")) {
                    if ("QUIZ".equals(ch.get("challengeType").asText())) {
                        javaQuizId = ch.get("id").asLong();
                        break;
                    }
                }
            }
        }
        assertThat(javaQuizId).isPositive();

        // Fetch student view (no answers exposed) & curator view via DB for test submission
        MvcResult playRes = mockMvc.perform(get("/api/challenges/" + javaQuizId).session(sessionA))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode playJson = objectMapper.readTree(playRes.getResponse().getContentAsString());
        for (JsonNode qNode : playJson.get("questions")) {
            assertThat(qNode.has("correctOption")).isFalse();
            assertThat(qNode.has("explanation")).isFalse();
        }

        // Inspect questions as Admin to get exact IDs and test real grading + persistence
        createUser("stg4_ch_admin", "TestPass@123", Role.ADMIN, null, "stg4_ch_admin@test.local");
        MockHttpSession adminSession = loginAndGetSession("stg4_ch_admin", "TestPass@123", "ADMIN");
        MvcResult curatorQs = mockMvc.perform(get("/api/challenges/" + javaQuizId + "/questions").session(adminSession))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode qNodes = objectMapper.readTree(curatorQs.getResponse().getContentAsString());
        assertThat(qNodes.size()).isEqualTo(playJson.get("questions").size());

        List<Map<String, Object>> perfectAnswers = new ArrayList<>();
        for (JsonNode qn : qNodes) {
            Map<String, Object> item = new HashMap<>();
            item.put("questionId", qn.get("id").asLong());
            item.put("selectedOption", qn.get("correctOption").asText());
            perfectAnswers.add(item);
        }

        // First submission awards full XP + FIRST_STEP and PRECISION_MASTER badges + saves attempt answers
        MvcResult firstSubmit = mockMvc.perform(post("/api/challenges/" + javaQuizId + "/submit")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("answers", perfectAnswers, "timeTakenSeconds", 42))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accuracyPercentage").value(100.0))
                .andExpect(jsonPath("$.passed").value(true))
                .andExpect(jsonPath("$.xpAwarded").value(40))
                .andExpect(jsonPath("$.newlyUnlockedBadges", hasSize(greaterThanOrEqualTo(2))))
                .andReturn();

        long firstAttemptId = objectMapper.readTree(firstSubmit.getResponse().getContentAsString()).get("attemptId").asLong();
        assertThat(challengeAttemptRepository.findWithDetailsById(firstAttemptId)).isPresent();
        assertThat(challengeAttemptAnswerRepository.findByAttemptIdOrderByIdAsc(firstAttemptId)).hasSize(qNodes.size());

        // Repeat identical submission awards 0 additional XP
        mockMvc.perform(post("/api/challenges/" + javaQuizId + "/submit")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("answers", perfectAnswers, "timeTakenSeconds", 25))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accuracyPercentage").value(100.0))
                .andExpect(jsonPath("$.xpAwarded").value(0));

        // Attempt detail ownership: Student A reads saved answers; Student B receives 403 Forbidden
        mockMvc.perform(get("/api/challenges/attempts/" + firstAttemptId).session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptId").value(firstAttemptId))
                .andExpect(jsonPath("$.feedback", hasSize(qNodes.size())));

        mockMvc.perform(get("/api/challenges/attempts/" + firstAttemptId).session(sessionB))
                .andExpect(status().isForbidden());

        // Role-driven personalized challenges endpoint works without driveId
        mockMvc.perform(get("/api/challenges/personalized?targetRole=JAVA_DEVELOPER").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));
    }

    private String wrongOption(String correct) {
        return "A".equalsIgnoreCase(correct) ? "B" : "A";
    }

    private User createUser(String username, String rawPassword, Role role, String department, String email) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setDepartment(department);
        user.setFullName(username);
        user.setEmail(email);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    private Student createStudent(User user, String roll, String name, String dept, int semester) {
        Student student = new Student();
        student.setUser(user);
        student.setRollNumber(roll);
        student.setName(name);
        student.setDepartment(dept);
        student.setSemester(semester);
        student.setSection("A");
        student.setEmail(user.getEmail());
        student.setJoiningDate(LocalDate.of(2024, 8, 1));
        return studentRepository.save(student);
    }

    private MockHttpSession loginAndGetSession(String username, String password, String selectedRole) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"role\":\"" + selectedRole + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
