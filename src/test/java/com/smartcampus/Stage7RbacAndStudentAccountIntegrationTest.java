package com.smartcampus;

import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentSubjectEnrollment;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.User;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
import com.smartcampus.repository.SubjectRepository;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage7RbacAndStudentAccountIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FacultyRepository facultyRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private FacultySubjectAssignmentRepository assignmentRepository;

    @Autowired
    private StudentSubjectEnrollmentRepository enrollmentRepository;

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
    void facultyIsBlockedFromAdminFeaturesAndSeesOnlyAssignedSubjectsAndEnrolledStudents() throws Exception {
        User ananyaUser = createUser("s7_ananya", "s7_ananya@test.local", "FacultyPass@123", "Ananya Rao", Role.FACULTY, "CSBS");
        User rahulUser = createUser("s7_rahul", "s7_rahul@test.local", "FacultyPass@123", "Rahul Sharma", Role.FACULTY, "CSBS");

        Faculty ananya = createFaculty("S7F001", "Ananya Rao", "s7_ananya@test.local", "CSBS", ananyaUser);
        Faculty rahul = createFaculty("S7F002", "Rahul Sharma", "s7_rahul@test.local", "CSBS", rahulUser);

        Subject python = createSubject("S7PY101", "Python Programming", "CSBS", 5);
        Subject java = createSubject("S7JV102", "Java Programming", "CSBS", 5);

        FacultySubjectAssignment pyAssign = new FacultySubjectAssignment();
        pyAssign.setFaculty(ananya);
        pyAssign.setSubject(python);
        pyAssign.setSection("A");
        pyAssign.setAcademicYear("2026-2027");
        assignmentRepository.save(pyAssign);

        FacultySubjectAssignment javaAssign = new FacultySubjectAssignment();
        javaAssign.setFaculty(rahul);
        javaAssign.setSubject(java);
        javaAssign.setSection("A");
        javaAssign.setAcademicYear("2026-2027");
        assignmentRepository.save(javaAssign);

        Student pyStudent = createStudent("S7STU001", "Py Student", "s7_py_stu@test.local", "CSBS", 5, "A", null);
        Student javaStudent = createStudent("S7STU002", "Java Student", "s7_java_stu@test.local", "CSBS", 5, "A", null);

        StudentSubjectEnrollment pyEnroll = new StudentSubjectEnrollment();
        pyEnroll.setStudent(pyStudent);
        pyEnroll.setSubject(python);
        pyEnroll.setSection("A");
        enrollmentRepository.save(pyEnroll);

        StudentSubjectEnrollment javaEnroll = new StudentSubjectEnrollment();
        javaEnroll.setStudent(javaStudent);
        javaEnroll.setSubject(java);
        javaEnroll.setSection("A");
        enrollmentRepository.save(javaEnroll);

        MockHttpSession ananyaSession = loginAndGetSession("s7_ananya", "FacultyPass@123", "FACULTY");

        // Blocked from Admin & Faculty management pages/APIs and Placement administration
        mockMvc.perform(get("/faculty.html").session(ananyaSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/students.html").session(ananyaSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/academics.html").session(ananyaSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/faculty").session(ananyaSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/faculty/" + rahul.getId()).session(ananyaSession)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/placement-gap/resources")
                        .session(ananyaSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // Allowed own profile only
        mockMvc.perform(get("/api/faculty/me").session(ananyaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facultyId").value("S7F001"));

        // Sees only Python Programming and only Python-enrolled student
        mockMvc.perform(get("/api/academics/subjects").session(ananyaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].subjectName", hasItem("Python Programming")))
                .andExpect(jsonPath("$[*].subjectName", not(hasItem("Java Programming"))));

        mockMvc.perform(get("/api/students").session(ananyaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].rollNumber", hasItem("S7STU001")))
                .andExpect(jsonPath("$[*].rollNumber", not(hasItem("S7STU002"))));

        // Cannot inspect Rahul's student or Rahul's subject enrollment by ID manipulation
        mockMvc.perform(get("/api/students/" + javaStudent.getId()).session(ananyaSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/academics/enrollments").param("subjectId", String.valueOf(java.getId())).session(ananyaSession))
                .andExpect(status().isForbidden());

        // Cannot mark attendance for Rahul's subject or Java-only student (even with spoofed facultyId)
        mockMvc.perform(post("/api/attendance")
                        .session(ananyaSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": %d,
                                  "facultyId": %d,
                                  "subjectId": %d,
                                  "subject": "Java Programming",
                                  "section": "A",
                                  "date": "2026-10-12",
                                  "status": "PRESENT"
                                }
                                """.formatted(javaStudent.getId(), rahul.getId(), java.getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/attendance")
                        .session(ananyaSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": %d,
                                  "facultyId": %d,
                                  "subjectId": %d,
                                  "subject": "Python Programming",
                                  "section": "A",
                                  "date": "2026-10-12",
                                  "status": "PRESENT"
                                }
                                """.formatted(javaStudent.getId(), ananya.getId(), python.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creatingStudentProvisionsIndividualAccountWithUsernameAndEmailLoginAndStrictIsolation() throws Exception {
        createUser("s7_global_admin", "s7_admin@test.local", "AdminPass@123", "Stage7 Admin", Role.ADMIN, null);
        MockHttpSession adminSession = loginAndGetSession("s7_global_admin", "AdminPass@123", "ADMIN");

        MvcResult createRes = mockMvc.perform(post("/api/students")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "S901",
                                  "name": "Megha Nair",
                                  "email": "s901@test.local",
                                  "phone": "9876543210",
                                  "department": "CSBS",
                                  "semester": 7,
                                  "section": "A",
                                  "joiningDate": "2026-08-01",
                                  "initialPassword": "StudentPass@123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loginUsername").value("s901"))
                .andExpect(jsonPath("$.initialPassword").doesNotExist())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createRes.getResponse().getContentAsString());
        Long studentId = createdJson.get("id").asLong();

        User createdUser = userRepository.findByUsername("s901").orElseThrow();
        assertThat(createdUser.getRole()).isEqualTo(Role.STUDENT);
        assertThat(passwordEncoder.matches("StudentPass@123", createdUser.getPassword())).isTrue();

        // Duplicate roll number or email rejected with 409 Conflict
        mockMvc.perform(post("/api/students")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "S901",
                                  "name": "Duplicate Roll",
                                  "email": "s902@test.local",
                                  "department": "CSBS",
                                  "semester": 7,
                                  "initialPassword": "StudentPass@123"
                                }
                                """))
                .andExpect(status().isConflict());

        // Login works with generated username (s901) AND registered email (s901@test.local)
        MockHttpSession studentByUsername = loginAndGetSession("s901", "StudentPass@123", "STUDENT");
        MockHttpSession studentByEmail = loginAndGetSession("s901@test.local", "StudentPass@123", "STUDENT");

        mockMvc.perform(get("/api/students/me").session(studentByUsername))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber").value("S901"))
                .andExpect(jsonPath("$.loginUsername").value("s901"));

        mockMvc.perform(get("/api/students/me").session(studentByEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("s901@test.local"));

        // Student cannot access directory, other students, faculty, or admin pages
        mockMvc.perform(get("/api/students").session(studentByUsername)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/" + studentId).session(studentByUsername)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/faculty").session(studentByUsername)).andExpect(status().isForbidden());
        mockMvc.perform(get("/students.html").session(studentByUsername)).andExpect(status().isForbidden());
        mockMvc.perform(get("/faculty.html").session(studentByUsername)).andExpect(status().isForbidden());
        mockMvc.perform(get("/academics.html").session(studentByUsername)).andExpect(status().isForbidden());
    }

    @Test
    void editingStudentUsernameUpdatesLinkedUserPreservesPasswordAndRejectsDuplicates() throws Exception {
        createUser("s7_edit_admin", "s7_edit_admin@test.local", "AdminPass@123", "Edit Admin", Role.ADMIN, null);
        createUser("existing_taken", "taken@test.local", "StudentPass@123", "Taken User", Role.STUDENT, "CSBS");
        MockHttpSession adminSession = loginAndGetSession("s7_edit_admin", "AdminPass@123", "ADMIN");

        MvcResult createRes = mockMvc.perform(post("/api/students")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "S902",
                                  "name": "Kiran Rao",
                                  "email": "s902@test.local",
                                  "department": "CSBS",
                                  "semester": 7,
                                  "initialPassword": "StudentPass@123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loginUsername").value("s902"))
                .andReturn();

        Long studentId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();
        String originalHash = userRepository.findByUsername("s902").orElseThrow().getPassword();

        // Duplicate username (case-insensitive) must fail with 409 and preserve old username
        mockMvc.perform(put("/api/students/" + studentId)
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "S902",
                                  "name": "Kiran Rao",
                                  "email": "s902@test.local",
                                  "department": "CSBS",
                                  "semester": 7,
                                  "loginUsername": "EXISTING_TAKEN"
                                }
                                """))
                .andExpect(status().isConflict());
        assertThat(userRepository.findByUsername("s902")).isPresent();

        // Update username to s902_new without touching password
        mockMvc.perform(put("/api/students/" + studentId)
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rollNumber": "S902",
                                  "name": "Kiran Rao",
                                  "email": "s902@test.local",
                                  "department": "CSBS",
                                  "semester": 7,
                                  "loginUsername": "s902_new"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginUsername").value("s902_new"));

        User updatedUser = userRepository.findByUsername("s902_new").orElseThrow();
        assertThat(updatedUser.getPassword()).isEqualTo(originalHash);
        assertThat(userRepository.findByUsername("s902")).isEmpty();

        // Old username no longer authenticates; new username and email authenticate
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "s902",
                                  "password": "StudentPass@123",
                                  "role": "STUDENT"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        loginAndGetSession("s902_new", "StudentPass@123", "STUDENT");
        loginAndGetSession("s902@test.local", "StudentPass@123", "STUDENT");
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

    private Faculty createFaculty(String fid, String name, String email, String department, User user) {
        Faculty faculty = new Faculty();
        faculty.setFacultyId(fid);
        faculty.setName(name);
        faculty.setEmail(email);
        faculty.setDepartment(department);
        faculty.setDesignation("Professor");
        faculty.setStatus(FacultyStatus.ACTIVE);
        faculty.setJoiningDate(LocalDate.of(2024, 7, 1));
        faculty.setUser(user);
        return facultyRepository.save(faculty);
    }

    private Subject createSubject(String code, String name, String department, int semester) {
        Subject subject = new Subject();
        subject.setSubjectCode(code);
        subject.setSubjectName(name);
        subject.setDepartment(department);
        subject.setSemester(semester);
        subject.setCredits(4);
        subject.setMaxInternalMarks(50);
        subject.setMaxExternalMarks(50);
        subject.setActive(true);
        return subjectRepository.save(subject);
    }

    private Student createStudent(String roll, String name, String email, String dept, int sem, String section, User user) {
        Student student = new Student();
        student.setRollNumber(roll);
        student.setName(name);
        student.setEmail(email);
        student.setDepartment(dept);
        student.setSemester(sem);
        student.setSection(section);
        student.setJoiningDate(LocalDate.of(2024, 8, 1));
        student.setUser(user);
        return studentRepository.save(student);
    }

    private MockHttpSession loginAndGetSession(String username, String password, String role) throws Exception {
        ResultActions res = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "%s",
                                  "role": "%s"
                                }
                                """.formatted(username, password, role)))
                .andExpect(status().isOk());
        return (MockHttpSession) res.andReturn().getRequest().getSession(false);
    }
}
