package com.smartcampus;

import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.repository.FacultyRepository;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage2VerificationIntegrationTest {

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
    void globalAdminVsDepartmentAdminRestrictionsAreEnforced() throws Exception {
        createUser("stage2_global_admin", "TestPass@123", Role.ADMIN, null, "stage2_global@test.local");
        createUser("stage2_cse_hod", "TestPass@123", Role.ADMIN, "Stage2 Computer Science", "stage2_hod@test.local");

        MockHttpSession globalSession = loginAndGetSession("stage2_global_admin", "TestPass@123", "ADMIN");
        MockHttpSession hodSession = loginAndGetSession("stage2_cse_hod", "TestPass@123", "ADMIN");

        MvcResult cseDeptRes = mockMvc.perform(post("/api/academics/departments")
                        .session(globalSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"STG2CSE\",\"name\":\"Stage2 Computer Science\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long cseDeptId = readId(cseDeptRes);

        MvcResult eceDeptRes = mockMvc.perform(post("/api/academics/departments")
                        .session(globalSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"STG2ECE\",\"name\":\"Stage2 Electronics\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long eceDeptId = readId(eceDeptRes);

        mockMvc.perform(post("/api/academics/departments")
                        .session(hodSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"STG2MEC\",\"name\":\"Stage2 Mechanical\"}"))
                .andExpect(status().isForbidden());

        // HOD dropdown only sees own department; Global Admin sees all (including test + pre-existing depts)
        mockMvc.perform(get("/api/academics/departments?activeOnly=true").session(hodSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Stage2 Computer Science"));

        mockMvc.perform(get("/api/academics/departments?activeOnly=true").session(globalSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$[*].name", hasItems("Stage2 Computer Science", "Stage2 Electronics")));

        // HOD creates section by valid departmentId; rejected when tampering another departmentId or unknown id
        mockMvc.perform(post("/api/academics/sections")
                        .session(hodSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"departmentId\":" + cseDeptId + ",\"semester\":5,\"sectionName\":\"A\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.department").value("Stage2 Computer Science"));

        mockMvc.perform(post("/api/academics/sections")
                        .session(hodSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"departmentId\":" + eceDeptId + ",\"semester\":5,\"sectionName\":\"A\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/academics/sections")
                        .session(globalSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"departmentId\":999999,\"semester\":5,\"sectionName\":\"A\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void fullStage2WorkflowFromAcademicMasterToFacultyAttendanceMarksAndStudentAnalytics() throws Exception {
        createUser("stage2_admin2", "TestPass@123", Role.ADMIN, "Stage2 Computer Science", "stage2_admin2@test.local");
        User facUser = createUser("stage2_faculty", "TestPass@123", Role.FACULTY, "Stage2 Computer Science", "stage2_fac@test.local");
        User stuUser = createUser("stage2_student", "TestPass@123", Role.STUDENT, "Stage2 Computer Science", "stage2_stu@test.local");
        User otherStuUser = createUser("stage2_other_stu", "TestPass@123", Role.STUDENT, "Stage2 Computer Science", "stage2_other@test.local");

        Faculty faculty = new Faculty();
        faculty.setFacultyId("S2-FAC-01");
        faculty.setName("Prof. Stage Two");
        faculty.setEmail(facUser.getEmail());
        faculty.setDepartment("Stage2 Computer Science");
        faculty.setDesignation("Assistant Professor");
        faculty.setJoiningDate(LocalDate.of(2023, 7, 1));
        faculty.setStatus(FacultyStatus.ACTIVE);
        faculty = facultyRepository.save(faculty);

        Student enrolledStudent = new Student();
        enrolledStudent.setRollNumber("S2-CS-001");
        enrolledStudent.setName("Stage2 Student");
        enrolledStudent.setDepartment("Stage2 Computer Science");
        enrolledStudent.setSemester(5);
        enrolledStudent.setSection("A");
        enrolledStudent.setEmail(stuUser.getEmail());
        enrolledStudent.setJoiningDate(LocalDate.of(2024, 8, 1));
        enrolledStudent.setUser(stuUser);
        enrolledStudent = studentRepository.save(enrolledStudent);

        Student unenrolledStudent = new Student();
        unenrolledStudent.setRollNumber("S2-CS-002");
        unenrolledStudent.setName("Unenrolled Student");
        unenrolledStudent.setDepartment("Stage2 Computer Science");
        unenrolledStudent.setSemester(5);
        unenrolledStudent.setSection("A");
        unenrolledStudent.setEmail(otherStuUser.getEmail());
        unenrolledStudent.setJoiningDate(LocalDate.of(2024, 8, 1));
        unenrolledStudent.setUser(otherStuUser);
        unenrolledStudent = studentRepository.save(unenrolledStudent);

        MockHttpSession globalSession2 = loginAndGetSession(
                createUser("stage2_global2", "TestPass@123", Role.ADMIN, null, "stage2_global2@test.local").getUsername(),
                "TestPass@123", "ADMIN");
        mockMvc.perform(post("/api/academics/departments")
                        .session(globalSession2)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CS200\",\"name\":\"Stage2 Computer Science\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/academics/departments")
                        .session(globalSession2)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"EC200\",\"name\":\"Stage2 Electronics\"}"))
                .andExpect(status().isCreated());

        MockHttpSession adminSession = loginAndGetSession("stage2_admin2", "TestPass@123", "ADMIN");
        MockHttpSession facultySession = loginAndGetSession("stage2_faculty", "TestPass@123", "FACULTY");
        MockHttpSession studentSession = loginAndGetSession("stage2_student", "TestPass@123", "STUDENT");
        MockHttpSession otherStudentSession = loginAndGetSession("stage2_other_stu", "TestPass@123", "STUDENT");

        // Faculty and Student cannot open /academics.html or create subjects
        mockMvc.perform(get("/academics.html").session(facultySession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/academics.html").session(studentSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/academics.html").session(adminSession)).andExpect(status().isOk());

        // Admin creates two subjects: DBMS (assigned) and Networks (unassigned to faculty)
        MvcResult dbmsRes = mockMvc.perform(post("/api/academics/subjects")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectCode\":\"S2CS501\",\"subjectName\":\"Database Systems\",\"department\":\"Stage2 Computer Science\",\"semester\":5,\"credits\":4,\"maxInternalMarks\":30,\"maxExternalMarks\":70}"))
                .andExpect(status().isCreated())
                .andReturn();
        long dbmsId = readId(dbmsRes);

        MvcResult netRes = mockMvc.perform(post("/api/academics/subjects")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectCode\":\"S2CS502\",\"subjectName\":\"Computer Networks\",\"department\":\"Stage2 Computer Science\",\"semester\":5,\"credits\":4,\"maxInternalMarks\":30,\"maxExternalMarks\":70}"))
                .andExpect(status().isCreated())
                .andReturn();
        long netId = readId(netRes);

        // Assign ONLY DBMS Sec A to faculty, and enroll ONLY enrolledStudent in DBMS
        mockMvc.perform(post("/api/academics/assignments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facultyId\":" + faculty.getId() + ",\"subjectId\":" + dbmsId + ",\"section\":\"A\",\"academicYear\":\"2025-26\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/academics/enrollments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + enrolledStudent.getId() + ",\"subjectId\":" + dbmsId + ",\"section\":\"A\"}"))
                .andExpect(status().isCreated());

        // Duplicate enrollment rejected
        mockMvc.perform(post("/api/academics/enrollments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + enrolledStudent.getId() + ",\"subjectId\":" + dbmsId + ",\"section\":\"A\"}"))
                .andExpect(status().isConflict());

        // Add semester timetable entry for Student CS Sem 5 Sec A
        TimetableEntry tt = new TimetableEntry();
        tt.setDepartment("Stage2 Computer Science");
        tt.setSemester(5);
        tt.setSection("A");
        tt.setSubject("Database Systems");
        tt.setFaculty(faculty);
        tt.setClassroom("S2-101");
        tt.setDayOfWeek(DayOfWeek.MONDAY);
        tt.setStartTime(LocalTime.of(9, 0));
        tt.setEndTime(LocalTime.of(10, 0));
        timetableEntryRepository.save(tt);

        // Faculty sees only DBMS in /api/academics/subjects and only enrolledStudent in /enrollments
        mockMvc.perform(get("/api/academics/subjects").session(facultySession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].subjectCode").value("S2CS501"));

        mockMvc.perform(get("/api/academics/enrollments").param("subjectId", String.valueOf(dbmsId)).session(facultySession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].studentRollNumber").value("S2-CS-001"));

        // Faculty and Student department dropdown APIs return only their relevant active department
        mockMvc.perform(get("/api/academics/departments?activeOnly=true").session(facultySession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Stage2 Computer Science"));

        mockMvc.perform(get("/api/academics/departments?activeOnly=true").session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Stage2 Computer Science"));

        // Faculty marks PRESENT attendance for DBMS + enrolledStudent -> 201, then edits to LATE -> 200
        MvcResult attRes = mockMvc.perform(post("/api/attendance")
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + enrolledStudent.getId() + ",\"facultyId\":" + faculty.getId()
                                + ",\"date\":\"2026-04-01\",\"subjectId\":" + dbmsId + ",\"subject\":\"Database Systems\",\"section\":\"A\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long attId = readId(attRes);

        mockMvc.perform(put("/api/attendance/" + attId)
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + enrolledStudent.getId() + ",\"facultyId\":" + faculty.getId()
                                + ",\"date\":\"2026-04-01\",\"subjectId\":" + dbmsId + ",\"subject\":\"Database Systems\",\"section\":\"A\",\"status\":\"LATE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LATE"));

        // Faculty marks second day ABSENT so Student has 1 attended / 2 total = 50%
        mockMvc.perform(post("/api/attendance")
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + enrolledStudent.getId() + ",\"facultyId\":" + faculty.getId()
                                + ",\"date\":\"2026-04-02\",\"subjectId\":" + dbmsId + ",\"subject\":\"Database Systems\",\"section\":\"A\",\"status\":\"ABSENT\"}"))
                .andExpect(status().isCreated());

        // Faculty is BLOCKED from marking attendance for unassigned subject (Networks) or unenrolled student
        mockMvc.perform(post("/api/attendance")
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + enrolledStudent.getId() + ",\"facultyId\":" + faculty.getId()
                                + ",\"date\":\"2026-04-03\",\"subjectId\":" + netId + ",\"subject\":\"Computer Networks\",\"section\":\"A\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/attendance")
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + unenrolledStudent.getId() + ",\"facultyId\":" + faculty.getId()
                                + ",\"date\":\"2026-04-03\",\"subjectId\":" + dbmsId + ",\"subject\":\"Database Systems\",\"section\":\"A\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isBadRequest());

        // Admin schedules DBMS exam & Networks exam
        MvcResult examRes = mockMvc.perform(post("/api/examinations")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examName\":\"Semester Final\",\"subjectId\":" + dbmsId + ",\"subject\":\"Database Systems\",\"department\":\"Stage2 Computer Science\",\"semester\":5,\"examDate\":\"2026-05-10\",\"startTime\":\"09:30\",\"endTime\":\"12:30\",\"maximumMarks\":100,\"passingMarks\":40}"))
                .andExpect(status().isCreated())
                .andReturn();
        long examId = readId(examRes);

        MvcResult netExamRes = mockMvc.perform(post("/api/examinations")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examName\":\"Networks Final\",\"subjectId\":" + netId + ",\"subject\":\"Computer Networks\",\"department\":\"Stage2 Computer Science\",\"semester\":5,\"examDate\":\"2026-05-12\",\"startTime\":\"09:30\",\"endTime\":\"12:30\",\"maximumMarks\":100,\"passingMarks\":40}"))
                .andExpect(status().isCreated())
                .andReturn();
        long netExamId = readId(netExamRes);

        // Faculty enters direct internal + external marks for enrolledStudent in DBMS exam
        mockMvc.perform(post("/api/exam-results")
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":" + examId + ",\"studentId\":" + enrolledStudent.getId() + ",\"internalMarks\":26,\"externalMarks\":58}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.marksObtained").value(84.0))
                .andExpect(jsonPath("$.internalMarks").value(26.0))
                .andExpect(jsonPath("$.externalMarks").value(58.0))
                .andExpect(jsonPath("$.resultStatus").value("PASS"));

        // Faculty cannot exceed max internal marks (30) or enter marks for unassigned Networks exam
        mockMvc.perform(post("/api/exam-results")
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":" + examId + ",\"studentId\":" + enrolledStudent.getId() + ",\"internalMarks\":35,\"externalMarks\":50}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/exam-results")
                        .session(facultySession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examId\":" + netExamId + ",\"studentId\":" + enrolledStudent.getId() + ",\"internalMarks\":20,\"externalMarks\":50}"))
                .andExpect(status().isForbidden());

        // Student sees ONLY own enrolled subjects, attendance breakdown (50%), marks (26+58), and timetable
        mockMvc.perform(get("/api/academics/student/overview").session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber", is("S2-CS-001")))
                .andExpect(jsonPath("$.totalClasses", is(2)))
                .andExpect(jsonPath("$.attendedClasses", is(1)))
                .andExpect(jsonPath("$.absentClasses", is(1)))
                .andExpect(jsonPath("$.overallAttendancePercentage", is(50.0)))
                .andExpect(jsonPath("$.enrolledSubjects", hasSize(1)))
                .andExpect(jsonPath("$.subjectAttendance", hasSize(1)))
                .andExpect(jsonPath("$.subjectAttendance[0].attendancePercentage", is(50.0)))
                .andExpect(jsonPath("$.marksAndResults", hasSize(1)))
                .andExpect(jsonPath("$.marksAndResults[0].internalMarks", is(26.0)))
                .andExpect(jsonPath("$.marksAndResults[0].externalMarks", is(58.0)))
                .andExpect(jsonPath("$.timetable", hasSize(1)));

        // Second student is isolated: cannot view first student's records and gets empty own overview
        mockMvc.perform(get("/api/exam-results?studentId=" + enrolledStudent.getId()).session(otherStudentSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/academics/student/overview").session(otherStudentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber", is("S2-CS-002")))
                .andExpect(jsonPath("$.totalClasses", is(0)))
                .andExpect(jsonPath("$.marksAndResults", hasSize(0)));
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

    private MockHttpSession loginAndGetSession(String username, String password, String selectedRole) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"role\":\"" + selectedRole + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
