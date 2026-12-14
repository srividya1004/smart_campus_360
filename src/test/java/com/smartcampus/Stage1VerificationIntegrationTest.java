package com.smartcampus;

import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.PasswordResetToken;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.PasswordResetTokenRepository;
import com.smartcampus.repository.StudentRepository;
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
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage1VerificationIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private FacultyRepository facultyRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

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
    void unauthenticatedRequestsRedirectPagesToLoginAndRejectApisWith401() throws Exception {
        String[] protectedPages = {
                "/",
                "/index.html",
                "/students.html",
                "/faculty.html",
                "/attendance.html",
                "/timetable.html",
                "/examinations.html",
                "/placements.html",
                "/notifications.html",
                "/placement-gap.html",
                "/challenges.html",
                "/success-center.html",
                "/leave.html"
        };
        for (String page : protectedPages) {
            mockMvc.perform(get(page))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login.html"));
        }

        String[] protectedApis = {
                "/api/students",
                "/api/faculty",
                "/api/attendance",
                "/api/timetable",
                "/api/examinations",
                "/api/exam-results",
                "/api/placements/drives",
                "/api/notifications",
                "/api/placement-gap/resources",
                "/api/challenges",
                "/api/success-center/me",
                "/api/leaves"
        };
        for (String api : protectedApis) {
            mockMvc.perform(get(api))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        }

        mockMvc.perform(get("/login.html")).andExpect(status().isOk());
        mockMvc.perform(get("/forgot-password.html")).andExpect(status().isOk());
        mockMvc.perform(get("/css/app.css")).andExpect(status().isOk());
        mockMvc.perform(get("/js/app.js")).andExpect(status().isOk());
        mockMvc.perform(get("/images/campus-hero.jpg")).andExpect(status().isOk());
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void forgotPasswordHonestSmtpErrorAndSingleUseResetEndToEnd() throws Exception {
        User user = createUser("reset_user", "reset_user@test.local", "OldPass#123", "Reset User", Role.STUDENT, "Computer Science");

        // Without CSRF, forgot-password is rejected
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"reset_user@test.local\"}"))
                .andExpect(status().isForbidden());

        // When SMTP is not configured locally, server returns honest 503 explaining SMTP env vars
        mockMvc.perform(post("/api/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"reset_user@test.local\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message", containsString("MAIL_HOST")));

        // Verify persisted single-use token flow (SHA-256 hash stored, plaintext never stored)
        String rawToken = "IntegrationTestSecureToken_12345";
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(java.util.HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256")
                        .digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        resetToken.setExpiresAt(java.time.Instant.now().plusSeconds(600));
        resetToken.setUsed(false);
        passwordResetTokenRepository.save(resetToken);

        mockMvc.perform(get("/api/auth/reset-password/validate").param("token", rawToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));

        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "token": "%s",
                                  "newPassword": "NewStrongPass#99",
                                  "confirmPassword": "NewStrongPass#99"
                                }
                                """.formatted(rawToken)))
                .andExpect(status().isOk());

        // Reuse must fail
        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "token": "%s",
                                  "newPassword": "AnotherPass#99",
                                  "confirmPassword": "AnotherPass#99"
                                }
                                """.formatted(rawToken)))
                .andExpect(status().isBadRequest());

        // New password must authenticate cleanly
        loginAndGetSession("reset_user", "NewStrongPass#99", "STUDENT");
    }

    @Test
    void sessionLoginRoleValidationRedirectAndLogoutWorkEndToEnd() throws Exception {
        createUser("stage1_hod_cs", "stage1_hod_cs@test.local", "TestPass#123", "CS HOD", Role.ADMIN, "Computer Science");

        // Role mismatch must reject and must not persist a session
        MvcResult mismatch = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "stage1_hod_cs",
                                  "password": "TestPass#123",
                                  "role": "STUDENT"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("does not match")))
                .andReturn();
        org.assertj.core.api.Assertions.assertThat(mismatch.getRequest().getSession(false)).isNull();

        // Matching role succeeds and persists authenticated session
        MockHttpSession session = loginAndGetSession("stage1_hod_cs", "TestPass#123", "ADMIN");

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("stage1_hod_cs"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.department").value("Computer Science"));

        mockMvc.perform(get("/index.html").session(session))
                .andExpect(status().isOk());

        // Logout invalidates session so /index.html redirects back to /login.html
        mockMvc.perform(post("/api/auth/logout").with(csrf()).session(session))
                .andExpect(status().isOk());

        mockMvc.perform(get("/index.html").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    @Test
    void globalAdminAndDepartmentAdminEnforceScopeAcrossRealDatabaseAndPersistStudentSection() throws Exception {
        createUser("stage1_global_admin", "stage1_global@test.local", "TestPass#123", "Global Admin", Role.ADMIN, null);
        createUser("stage1_cs_admin", "stage1_cs@test.local", "TestPass#123", "CS Dept Admin", Role.ADMIN, "Stage1 Computer Science");

        MockHttpSession globalSession = loginAndGetSession("stage1_global_admin", "TestPass#123", "ADMIN");
        MockHttpSession csHodSession = loginAndGetSession("stage1_cs_admin", "TestPass#123", "ADMIN");

        // Ensure an isolated CSBS student exists within this @Transactional test scope
        mockMvc.perform(post("/api/students")
                        .with(csrf())
                        .session(globalSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "STG1-CSBS-900",
                                  "name": "Stage One CSBS Student",
                                  "email": "stg1csbs900@test.local",
                                  "phone": "9876543200",
                                  "department": "CSBS",
                                  "semester": 4,
                                  "section": "A",
                                  "joiningDate": "2026-08-10",
                                  "initialPassword": "StudentPass#123"
                                }
                                """))
                .andExpect(status().isCreated());

        // Global Admin creates an isolated CS student with the new Stage 1 Section field persisted to MySQL
        MvcResult createResult = mockMvc.perform(post("/api/students")
                        .with(csrf())
                        .session(globalSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "STG1-CS-901",
                                  "name": "Stage One Test Student",
                                  "email": "stg1cs901@test.local",
                                  "phone": "9876543210",
                                  "department": "Stage1 Computer Science",
                                  "semester": 4,
                                  "section": "B",
                                  "joiningDate": "2026-08-10",
                                  "initialPassword": "StudentPass#123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.section").value("B"))
                .andReturn();

        // Global Admin sees multiple departments including genuine CSBS and newly created Computer Science record
        mockMvc.perform(get("/api/students").session(globalSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].department", hasItem("CSBS")))
                .andExpect(jsonPath("$[*].department", hasItem("Stage1 Computer Science")));

        Long createdId = objectMapper
                .readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        Student persisted = studentRepository.findById(createdId).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(persisted.getSection()).isEqualTo("B");

        // Department Admin ("Stage1 Computer Science") sees only Stage1 Computer Science records, never CSBS
        mockMvc.perform(get("/api/students").session(csHodSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].department", everyItem(is("Stage1 Computer Science"))))
                .andExpect(jsonPath("$[*].department", not(hasItem("CSBS"))));

        // Department Admin cannot read, modify, or create records in CSBS
        Student csbsStudent = studentRepository.findAll().stream()
                .filter(s -> "CSBS".equalsIgnoreCase(s.getDepartment()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/api/students/" + csbsStudent.getId()).session(csHodSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/students")
                        .with(csrf())
                        .session(csHodSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "STG1-CSBS-902",
                                  "name": "Unauthorized Cross Dept",
                                  "email": "crossdept@test.local",
                                  "phone": "9876543211",
                                  "department": "CSBS",
                                  "semester": 5,
                                  "section": "A"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Department Admin can manage own-department attendance, timetable, exams, and faculty
        mockMvc.perform(get("/api/faculty").session(csHodSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/attendance").session(csHodSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/timetable").session(csHodSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/examinations").session(csHodSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/exam-results").session(csHodSession)).andExpect(status().isOk());

        // Department Admin can update & delete own-department student
        mockMvc.perform(put("/api/students/" + createdId)
                        .with(csrf())
                        .session(csHodSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "STG1-CS-901",
                                  "name": "Stage One Test Student",
                                  "email": "stg1cs901@test.local",
                                  "phone": "9876543210",
                                  "department": "Stage1 Computer Science",
                                  "semester": 4,
                                  "section": "C",
                                  "joiningDate": "2026-08-10"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.section").value("C"));

        mockMvc.perform(delete("/api/students/" + createdId).with(csrf()).session(csHodSession))
                .andExpect(status().isNoContent());
    }

    @Test
    void existingModulesRemainFunctionalForFacultyAndStudentRoles() throws Exception {
        createUser("stage1_faculty", "stg1faculty@test.local", "TestPass#123", "Dr. Stage One Faculty", Role.FACULTY, "Computer Science");
        Faculty facultyProfile = new Faculty();
        facultyProfile.setFacultyId("STG1-FAC-01");
        facultyProfile.setName("Dr. Stage One Faculty");
        facultyProfile.setEmail("stg1faculty@test.local");
        facultyProfile.setDepartment("Computer Science");
        facultyProfile.setDesignation("Assistant Professor");
        facultyProfile.setJoiningDate(LocalDate.of(2023, 7, 1));
        facultyProfile.setStatus(FacultyStatus.ACTIVE);
        facultyRepository.save(facultyProfile);
        // Use an unlinked faculty email check safely: create standalone student + user for student test
        User studentUser = createUser("stage1_student", "stg1student@test.local", "TestPass#123", "Test Student", Role.STUDENT, "Computer Science");
        Student linkedStudent = new Student();
        linkedStudent.setRollNumber("STG1-STU-01");
        linkedStudent.setName("Test Student");
        linkedStudent.setEmail("stg1student@test.local");
        linkedStudent.setDepartment("Computer Science");
        linkedStudent.setSemester(6);
        linkedStudent.setSection("A");
        linkedStudent.setJoiningDate(LocalDate.of(2024, 8, 1));
        linkedStudent.setUser(studentUser);
        studentRepository.save(linkedStudent);

        MockHttpSession facultySession = loginAndGetSession("stage1_faculty", "TestPass#123", "FACULTY");
        MockHttpSession studentSession = loginAndGetSession("stage1_student", "TestPass#123", "STUDENT");

        // Faculty access across existing modules + blocked admin/faculty management directories
        mockMvc.perform(get("/index.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/students.html").session(facultySession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/faculty.html").session(facultySession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/attendance.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/timetable.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/examinations.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/notifications.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/placement-gap.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/challenges.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/leave.html").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/students").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/faculty").session(facultySession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/faculty/me").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/attendance").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/timetable").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/examinations").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/exam-results").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications").session(facultySession)).andExpect(status().isOk());
        mockMvc.perform(get("/placements.html").session(facultySession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/success-center.html").session(facultySession)).andExpect(status().isForbidden());

        // Student access across existing modules + blocked admin/faculty directories
        mockMvc.perform(get("/index.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/attendance.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/timetable.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/examinations.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/placements.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/notifications.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/placement-gap.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/challenges.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/success-center.html").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/leave.html").session(studentSession)).andExpect(status().isOk());

        mockMvc.perform(get("/students.html").session(studentSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/faculty.html").session(studentSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students").session(studentSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/faculty").session(studentSession)).andExpect(status().isForbidden());

        mockMvc.perform(get("/api/attendance").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/timetable").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/examinations").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/exam-results").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/placements/drives").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/placements/applications").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/placement-gap/drives").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/placement-gap/skills/me").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/placement-gap/resources").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/placement-gap/progress/me").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/challenges").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/success-center/me").session(studentSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/leaves").session(studentSession)).andExpect(status().isOk());
    }

    private User createUser(String username, String email, String rawPassword, String fullName, Role role, String department) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setFullName(fullName);
        user.setRole(role);
        user.setDepartment(department);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    private MockHttpSession loginAndGetSession(String username, String password, String role) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "%s",
                                  "role": "%s"
                                }
                                """.formatted(username, password, role)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
