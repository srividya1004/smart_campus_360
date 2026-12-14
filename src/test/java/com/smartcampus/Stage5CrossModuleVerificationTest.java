package com.smartcampus;

import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.PasswordResetToken;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.PasswordResetTokenRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage5CrossModuleVerificationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private FacultyRepository facultyRepository;

    @Autowired
    private TimetableEntryRepository timetableEntryRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private ExaminationRepository examinationRepository;

    @Autowired
    private ExamResultRepository examResultRepository;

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
    void timetableConflictPreventionEnforcesAllThreeOverlapRulesAndAllowsSelfUpdate() throws Exception {
        createUser("s5_tt_admin", "TestPass@123", Role.ADMIN, null, "s5_tt_admin@test.local");
        Faculty fac1 = createFaculty("S5-FAC-1", "Prof. Alpha", "s5_f1@test.local", "Stage5 Dept");
        Faculty fac2 = createFaculty("S5-FAC-2", "Prof. Beta", "s5_f2@test.local", "Stage5 Dept");
        MockHttpSession adminSession = loginAndGetSession("s5_tt_admin", "TestPass@123", "ADMIN");

        MvcResult createdRes = mockMvc.perform(post("/api/timetable")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"Stage5 Dept\",\"semester\":6,\"section\":\"A\",\"subject\":\"Algorithms\",\"facultyId\":"
                                + fac1.getId() + ",\"classroom\":\"Room-S5-101\",\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:00\",\"endTime\":\"10:00\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long entryId = objectMapper.readTree(createdRes.getResponse().getContentAsString()).get("id").asLong();

        // Conflict 1: Same faculty overlapping time (different room & section) -> 409
        mockMvc.perform(post("/api/timetable")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"Stage5 Dept\",\"semester\":6,\"section\":\"B\",\"subject\":\"Networks\",\"facultyId\":"
                                + fac1.getId() + ",\"classroom\":\"Room-S5-102\",\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:30\",\"endTime\":\"10:30\"}"))
                .andExpect(status().isConflict());

        // Conflict 2: Same classroom overlapping time (different faculty & section) -> 409
        mockMvc.perform(post("/api/timetable")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"Stage5 Dept\",\"semester\":6,\"section\":\"B\",\"subject\":\"Networks\",\"facultyId\":"
                                + fac2.getId() + ",\"classroom\":\"Room-S5-101\",\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:15\",\"endTime\":\"10:15\"}"))
                .andExpect(status().isConflict());

        // Conflict 3: Same dept + semester + section overlapping time -> 409
        mockMvc.perform(post("/api/timetable")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"Stage5 Dept\",\"semester\":6,\"section\":\"A\",\"subject\":\"DBMS\",\"facultyId\":"
                                + fac2.getId() + ",\"classroom\":\"Room-S5-103\",\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:30\",\"endTime\":\"10:30\"}"))
                .andExpect(status().isConflict());

        // Self-update does NOT conflict with itself -> 200
        mockMvc.perform(put("/api/timetable/" + entryId)
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"Stage5 Dept\",\"semester\":6,\"section\":\"A\",\"subject\":\"Algorithms\",\"facultyId\":"
                                + fac1.getId() + ",\"classroom\":\"Room-S5-101\",\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:00\",\"endTime\":\"10:15\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endTime").value("10:15:00"));
    }

    @Test
    void successCenterAndLeaveImpactWorkEndToEndWithStrictIsolation() throws Exception {
        createUser("s5_admin", "TestPass@123", Role.ADMIN, null, "s5_admin@test.local");
        User stuAUser = createUser("s5_stu_a", "TestPass@123", Role.STUDENT, "Stage5 CSE", "s5_sa@test.local");
        User stuBUser = createUser("s5_stu_b", "TestPass@123", Role.STUDENT, "Stage5 CSE", "s5_sb@test.local");
        Student stuA = createStudent(stuAUser, "S5-001", "Meera Krishnan", "Stage5 CSE", 6, "A");
        createStudent(stuBUser, "S5-002", "Karan Joshi", "Stage5 CSE", 6, "A");
        Faculty fac = createFaculty("S5-FAC-3", "Prof. Gamma", "s5_f3@test.local", "Stage5 CSE");

        LocalDate upcomingMonday = nextWeekday(LocalDate.now().plusDays(1), DayOfWeek.MONDAY);

        TimetableEntry tt = new TimetableEntry();
        tt.setDepartment("Stage5 CSE");
        tt.setSemester(6);
        tt.setSection("A");
        tt.setSubject("Operating Systems");
        tt.setFaculty(fac);
        tt.setClassroom("S5-LAB");
        tt.setDayOfWeek(DayOfWeek.MONDAY);
        tt.setStartTime(LocalTime.of(10, 0));
        tt.setEndTime(LocalTime.of(11, 0));
        timetableEntryRepository.save(tt);

        Attendance a1 = new Attendance();
        a1.setStudent(stuA);
        a1.setFaculty(fac);
        a1.setAttendanceDate(LocalDate.now().minusDays(2));
        a1.setSubject("Operating Systems");
        a1.setStatus(AttendanceStatus.PRESENT);
        attendanceRepository.save(a1);

        Attendance a2 = new Attendance();
        a2.setStudent(stuA);
        a2.setFaculty(fac);
        a2.setAttendanceDate(LocalDate.now().minusDays(1));
        a2.setSubject("Operating Systems");
        a2.setStatus(AttendanceStatus.ABSENT);
        attendanceRepository.save(a2);

        Examination exam = new Examination();
        exam.setExamName("OS Midterm");
        exam.setSubject("Operating Systems");
        exam.setDepartment("Stage5 CSE");
        exam.setSemester(6);
        exam.setExamDate(upcomingMonday);
        exam.setStartTime(LocalTime.of(11, 30));
        exam.setEndTime(LocalTime.of(13, 0));
        exam.setMaximumMarks(100);
        exam.setPassingMarks(40);
        exam = examinationRepository.save(exam);

        ExamResult failResult = new ExamResult();
        failResult.setExamination(exam);
        failResult.setStudent(stuA);
        failResult.setMarksObtained(32.0);
        failResult.setPercentage(32.0);
        failResult.setResultStatus(ResultStatus.FAIL);
        examResultRepository.save(failResult);

        MockHttpSession adminSession = loginAndGetSession("s5_admin", "TestPass@123", "ADMIN");
        MockHttpSession stuASession = loginAndGetSession("s5_stu_a", "TestPass@123", "STUDENT");
        MockHttpSession stuBSession = loginAndGetSession("s5_stu_b", "TestPass@123", "STUDENT");

        // Student Success Center computes HIGH risk (50% attendance, 32% marks), recovery plan, readiness & timeline
        mockMvc.perform(get("/api/success-center/me").session(stuASession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.attendancePercentage").value(50.0))
                .andExpect(jsonPath("$.averageMarksPercentage").value(32.0))
                .andExpect(jsonPath("$.recommendations", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.readinessScore.normalizedScore").isNumber())
                .andExpect(jsonPath("$.timeline", hasSize(greaterThanOrEqualTo(2))));

        // Peer Student B blocked from Student A's success center
        mockMvc.perform(get("/api/success-center/students/" + stuA.getId()).session(stuBSession))
                .andExpect(status().isForbidden());

        // Smart Leave Impact Checker detects scheduled Monday class & low-attendance warning
        mockMvc.perform(post("/api/leaves/impact-check")
                        .session(stuASession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"" + upcomingMonday + "\",\"endDate\":\"" + upcomingMonday + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.affectedClassCount").value(1))
                .andExpect(jsonPath("$.belowThresholdWarning").value(true));

        // Submit leave -> Admin approves -> Reviewed leave cannot be edited or deleted -> Student B isolated
        MvcResult leaveRes = mockMvc.perform(post("/api/leaves")
                        .session(stuASession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"" + upcomingMonday.plusDays(1) + "\",\"endDate\":\"" + upcomingMonday.plusDays(2) + "\",\"reason\":\"Medical consultation\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long leaveId = objectMapper.readTree(leaveRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/leaves/" + leaveId).session(stuBSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/leaves/" + leaveId + "/review")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"adminRemarks\":\"Approved medical leave\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(delete("/api/leaves/" + leaveId).session(stuASession).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void passwordResetTokenIsSingleUseHashedAndUpdatesPassword() throws Exception {
        User user = createUser("s5_reset_user", "OldPass@123", Role.STUDENT, "Stage5 CSE", "s5_reset@test.local");
        String rawToken = "Stage5-Secure-Reset-Token-Value-987654";

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(sha256Hex(rawToken));
        token.setExpiresAt(Instant.now().plus(20, ChronoUnit.MINUTES));
        token.setUsed(false);
        passwordResetTokenRepository.save(token);

        mockMvc.perform(get("/api/auth/reset-password/validate").param("token", rawToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));

        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"NewStrong@456\",\"confirmPassword\":\"NewStrong@456\"}"))
                .andExpect(status().isOk());

        // Single-use: repeating reset with same token must fail
        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"Another@789\",\"confirmPassword\":\"Another@789\"}"))
                .andExpect(status().isBadRequest());

        // User can log in with the new BCrypt-hashed password
        loginAndGetSession("s5_reset_user", "NewStrong@456", "STUDENT");
    }

    private LocalDate nextWeekday(LocalDate from, DayOfWeek target) {
        LocalDate d = from;
        while (d.getDayOfWeek() != target) {
            d = d.plusDays(1);
        }
        return d;
    }

    private String sha256Hex(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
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

    private Faculty createFaculty(String facultyId, String name, String email, String dept) {
        Faculty faculty = new Faculty();
        faculty.setFacultyId(facultyId);
        faculty.setName(name);
        faculty.setEmail(email);
        faculty.setDepartment(dept);
        faculty.setDesignation("Assistant Professor");
        faculty.setJoiningDate(LocalDate.of(2023, 7, 1));
        faculty.setStatus(FacultyStatus.ACTIVE);
        return facultyRepository.save(faculty);
    }

    private Student createStudent(User user, String roll, String name, String dept, int semester, String section) {
        Student student = new Student();
        student.setUser(user);
        student.setRollNumber(roll);
        student.setName(name);
        student.setDepartment(dept);
        student.setSemester(semester);
        student.setSection(section);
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
