package com.smartcampus;

import com.smartcampus.entity.AcademicDepartment;
import com.smartcampus.entity.AcademicSection;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentSubjectEnrollment;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.User;
import com.smartcampus.repository.AcademicDepartmentRepository;
import com.smartcampus.repository.AcademicSectionRepository;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.ExaminationRepository;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage8GlobalSyncIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AcademicDepartmentRepository departmentRepository;

    @Autowired
    private AcademicSectionRepository sectionRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private FacultyRepository facultyRepository;

    @Autowired
    private FacultySubjectAssignmentRepository assignmentRepository;

    @Autowired
    private StudentSubjectEnrollmentRepository enrollmentRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private ExaminationRepository examinationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void departmentRenameAndSubjectUpdateSynchronizeRelatedTablesInSameTransaction() throws Exception {
        User admin = new User();
        admin.setUsername("s8_global_admin");
        admin.setEmail("s8_admin@test.local");
        admin.setFullName("Stage8 Admin");
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        admin.setPassword(passwordEncoder.encode("AdminPass@123"));
        userRepository.save(admin);

        AcademicDepartment dept = new AcademicDepartment();
        dept.setCode("S8OLD");
        dept.setName("Stage8 Old Dept");
        dept.setActive(true);
        dept = departmentRepository.save(dept);

        AcademicSection section = new AcademicSection();
        section.setDepartment("Stage8 Old Dept");
        section.setSemester(5);
        section.setSectionName("A");
        section.setActive(true);
        section = sectionRepository.save(section);

        Subject subject = new Subject();
        subject.setSubjectCode("S8SUB1");
        subject.setSubjectName("Old Subject Name");
        subject.setDepartment("Stage8 Old Dept");
        subject.setSemester(5);
        subject.setCredits(4);
        subject.setMaxInternalMarks(50);
        subject.setMaxExternalMarks(50);
        subject.setActive(true);
        subject = subjectRepository.save(subject);

        Student student = new Student();
        student.setRollNumber("S8STU01");
        student.setName("Sync Student");
        student.setEmail("s8stu01@test.local");
        student.setDepartment("Stage8 Old Dept");
        student.setSemester(5);
        student.setSection("A");
        student = studentRepository.save(student);

        Faculty faculty = new Faculty();
        faculty.setFacultyId("S8FAC01");
        faculty.setName("Sync Faculty");
        faculty.setEmail("s8fac01@test.local");
        faculty.setDepartment("Stage8 Old Dept");
        faculty.setDesignation("Professor");
        faculty.setStatus(FacultyStatus.ACTIVE);
        faculty = facultyRepository.save(faculty);

        Attendance att = new Attendance();
        att.setStudent(student);
        att.setFaculty(faculty);
        att.setSubject("Old Subject Name");
        att.setSubjectEntity(subject);
        att.setAttendanceDate(LocalDate.of(2026, 9, 10));
        att.setStatus(AttendanceStatus.PRESENT);
        att = attendanceRepository.save(att);

        Examination exam = new Examination();
        exam.setExamName("Midterm");
        exam.setSubject("Old Subject Name");
        exam.setSubjectEntity(subject);
        exam.setDepartment("Stage8 Old Dept");
        exam.setSemester(5);
        exam.setExamDate(LocalDate.of(2026, 10, 1));
        exam.setStartTime(LocalTime.of(9, 0));
        exam.setEndTime(LocalTime.of(12, 0));
        exam.setMaximumMarks(100);
        exam.setPassingMarks(40);
        exam = examinationRepository.save(exam);

        MockHttpSession adminSession = (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"s8_global_admin\",\"password\":\"AdminPass@123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);

        // 1. Rename Department -> synchronizes section, subject, student, faculty, exam
        mockMvc.perform(put("/api/academics/departments/" + dept.getId())
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"S8NEW\",\"name\":\"Stage8 Renamed Dept\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Stage8 Renamed Dept"));

        assertThat(sectionRepository.findById(section.getId()).orElseThrow().getDepartment()).isEqualTo("Stage8 Renamed Dept");
        assertThat(subjectRepository.findById(subject.getId()).orElseThrow().getDepartment()).isEqualTo("Stage8 Renamed Dept");
        assertThat(studentRepository.findById(student.getId()).orElseThrow().getDepartment()).isEqualTo("Stage8 Renamed Dept");
        assertThat(facultyRepository.findById(faculty.getId()).orElseThrow().getDepartment()).isEqualTo("Stage8 Renamed Dept");
        assertThat(examinationRepository.findById(exam.getId()).orElseThrow().getDepartment()).isEqualTo("Stage8 Renamed Dept");

        // 2. Rename Subject -> synchronizes linked Attendance and Examination
        mockMvc.perform(put("/api/academics/subjects/" + subject.getId())
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "subjectCode": "S8SUB1",
                                  "subjectName": "Updated Subject Name",
                                  "department": "Stage8 Renamed Dept",
                                  "semester": 6,
                                  "credits": 4,
                                  "maxInternalMarks": 50,
                                  "maxExternalMarks": 50,
                                  "active": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectName").value("Updated Subject Name"));

        assertThat(attendanceRepository.findById(att.getId()).orElseThrow().getSubject()).isEqualTo("Updated Subject Name");
        Examination syncedExam = examinationRepository.findById(exam.getId()).orElseThrow();
        assertThat(syncedExam.getSubject()).isEqualTo("Updated Subject Name");
        assertThat(syncedExam.getSemester()).isEqualTo(6);

        // 3. Safe delete checks prevent orphaned/FK crashes
        mockMvc.perform(delete("/api/students/" + student.getId()).session(adminSession).with(csrf()))
                .andExpect(status().isConflict());

        FacultySubjectAssignment assign = new FacultySubjectAssignment();
        assign.setFaculty(faculty);
        assign.setSubject(subject);
        assign.setSection("A");
        assign.setAcademicYear("2026-2027");
        assignmentRepository.save(assign);

        StudentSubjectEnrollment enroll = new StudentSubjectEnrollment();
        enroll.setStudent(student);
        enroll.setSubject(subject);
        enroll.setSection("A");
        enrollmentRepository.save(enroll);

        mockMvc.perform(delete("/api/academics/departments/" + dept.getId()).session(adminSession).with(csrf()))
                .andExpect(status().isConflict());
    }
}
