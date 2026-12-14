package com.smartcampus.service;

import com.smartcampus.dto.AcademicDepartmentDto;
import com.smartcampus.dto.AcademicSectionDto;
import com.smartcampus.dto.FacultySubjectAssignmentDto;
import com.smartcampus.dto.StudentAcademicDashboardDto;
import com.smartcampus.dto.StudentSubjectEnrollmentDto;
import com.smartcampus.dto.SubjectDto;
import com.smartcampus.entity.AcademicDepartment;
import com.smartcampus.entity.AcademicSection;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentSubjectEnrollment;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AcademicDepartmentRepository;
import com.smartcampus.repository.AcademicSectionRepository;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
import com.smartcampus.repository.SubjectRepository;
import com.smartcampus.repository.TimetableEntryRepository;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcademicManagementServiceTest {

    @Mock
    private AcademicDepartmentRepository departmentRepository;

    @Mock
    private AcademicSectionRepository sectionRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private FacultySubjectAssignmentRepository assignmentRepository;

    @Mock
    private StudentSubjectEnrollmentRepository enrollmentRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @InjectMocks
    private AcademicManagementService academicService;

    @Test
    void globalAdminCanCreateDepartmentAndHodIsBlocked() {
        Authentication globalAuth = auth("global_admin", "ROLE_ADMIN");
        Authentication hodAuth = auth("cse_hod", "ROLE_ADMIN");

        User globalUser = buildUser(1L, "global_admin", Role.ADMIN, null);
        User hodUser = buildUser(2L, "cse_hod", Role.ADMIN, "Computer Science");

        when(userRepository.findByUsername("global_admin")).thenReturn(Optional.of(globalUser));
        when(userRepository.findByUsername("cse_hod")).thenReturn(Optional.of(hodUser));
        when(departmentRepository.existsByCodeIgnoreCase("CSE")).thenReturn(false);
        when(departmentRepository.existsByNameIgnoreCase("Computer Science")).thenReturn(false);
        when(departmentRepository.save(any(AcademicDepartment.class))).thenAnswer(inv -> {
            AcademicDepartment saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        AcademicDepartmentDto dto = new AcademicDepartmentDto();
        dto.setCode("cse");
        dto.setName("Computer Science");

        AcademicDepartmentDto created = academicService.createDepartment(dto, globalAuth);
        assertThat(created.getId()).isEqualTo(10L);
        assertThat(created.getCode()).isEqualTo("CSE");

        assertThatThrownBy(() -> academicService.createDepartment(dto, hodAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void departmentAdminCannotCreateSubjectForAnotherDepartment() {
        Authentication hodAuth = auth("cse_hod", "ROLE_ADMIN");
        when(userRepository.findByUsername("cse_hod"))
                .thenReturn(Optional.of(buildUser(2L, "cse_hod", Role.ADMIN, "Computer Science")));

        SubjectDto dto = new SubjectDto();
        dto.setSubjectCode("EC301");
        dto.setSubjectName("Digital Electronics");
        dto.setDepartment("Electronics");
        dto.setSemester(3);
        dto.setMaxInternalMarks(30);
        dto.setMaxExternalMarks(70);

        assertThatThrownBy(() -> academicService.createSubject(dto, hodAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void createSectionRejectsDuplicateSection() {
        Authentication globalAuth = auth("global_admin", "ROLE_ADMIN");
        when(userRepository.findByUsername("global_admin"))
                .thenReturn(Optional.of(buildUser(1L, "global_admin", Role.ADMIN, null)));
        when(sectionRepository.existsByDepartmentIgnoreCaseAndSemesterAndSectionNameIgnoreCase("Computer Science", 5, "A"))
                .thenReturn(true);

        AcademicSectionDto dto = new AcademicSectionDto();
        dto.setDepartment("Computer Science");
        dto.setSemester(5);
        dto.setSectionName("a");

        assertThatThrownBy(() -> academicService.createSection(dto, globalAuth))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void assignSubjectToFacultyRejectsInactiveFacultyAndDuplicates() {
        Authentication globalAuth = auth("global_admin", "ROLE_ADMIN");

        Faculty inactiveFaculty = buildFaculty(5L, "FAC-05", "Dr. Rao", "Computer Science", FacultyStatus.INACTIVE);
        Subject subject = buildSubject(7L, "CS501", "DBMS", "Computer Science", 5, 30, 70);

        when(facultyRepository.findById(5L)).thenReturn(Optional.of(inactiveFaculty));
        when(subjectRepository.findById(7L)).thenReturn(Optional.of(subject));

        FacultySubjectAssignmentDto dto = new FacultySubjectAssignmentDto();
        dto.setFacultyId(5L);
        dto.setSubjectId(7L);
        dto.setSection("A");
        dto.setAcademicYear("2025-26");

        assertThatThrownBy(() -> academicService.assignSubjectToFaculty(dto, globalAuth))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void studentAcademicOverviewComputesSubjectAttendanceOverallAndMarks() {
        Authentication studentAuth = auth("stu1", "ROLE_STUDENT");
        User user = buildUser(3L, "stu1", Role.STUDENT, "Computer Science");
        Student student = buildStudent(20L, "CS001", "Vidya", "Computer Science", 5, "A", user);
        Faculty faculty = buildFaculty(4L, "FAC-01", "Dr. Nair", "Computer Science", FacultyStatus.ACTIVE);
        Subject dbms = buildSubject(11L, "CS501", "DBMS", "Computer Science", 5, 30, 70);
        StudentSubjectEnrollment enrollment = new StudentSubjectEnrollment();
        ReflectionTestUtils.setField(enrollment, "id", 100L);
        enrollment.setStudent(student);
        enrollment.setSubject(dbms);
        enrollment.setSection("A");

        Attendance a1 = new Attendance();
        ReflectionTestUtils.setField(a1, "id", 201L);
        a1.setStudent(student);
        a1.setFaculty(faculty);
        a1.setSubject("DBMS");
        a1.setSubjectEntity(dbms);
        a1.setAttendanceDate(LocalDate.of(2026, 2, 10));
        a1.setStatus(AttendanceStatus.PRESENT);

        Attendance a2 = new Attendance();
        ReflectionTestUtils.setField(a2, "id", 202L);
        a2.setStudent(student);
        a2.setFaculty(faculty);
        a2.setSubject("DBMS");
        a2.setSubjectEntity(dbms);
        a2.setAttendanceDate(LocalDate.of(2026, 2, 11));
        a2.setStatus(AttendanceStatus.ABSENT);

        Examination exam = new Examination();
        ReflectionTestUtils.setField(exam, "id", 301L);
        exam.setExamName("Final Exam");
        exam.setSubject("DBMS");
        exam.setSubjectEntity(dbms);
        exam.setDepartment("Computer Science");
        exam.setSemester(5);
        exam.setExamDate(LocalDate.of(2026, 3, 1));
        exam.setStartTime(LocalTime.of(9, 30));
        exam.setEndTime(LocalTime.of(12, 30));
        exam.setMaximumMarks(100);
        exam.setPassingMarks(40);

        ExamResult result = new ExamResult();
        ReflectionTestUtils.setField(result, "id", 401L);
        result.setExamination(exam);
        result.setStudent(student);
        result.setInternalMarks(26.0);
        result.setExternalMarks(58.0);
        result.setMarksObtained(84.0);
        result.setPercentage(84.0);
        result.setResultStatus(ResultStatus.PASS);

        TimetableEntry tt = new TimetableEntry();
        ReflectionTestUtils.setField(tt, "id", 501L);
        tt.setDepartment("Computer Science");
        tt.setSemester(5);
        tt.setSection("A");
        tt.setSubject("DBMS");
        tt.setFaculty(faculty);
        tt.setClassroom("LH-101");
        tt.setDayOfWeek(DayOfWeek.MONDAY);
        tt.setStartTime(LocalTime.of(9, 0));
        tt.setEndTime(LocalTime.of(10, 0));

        when(userRepository.findByUsername("stu1")).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(3L)).thenReturn(Optional.of(student));
        when(enrollmentRepository.findByStudentIdOrderByIdAsc(20L)).thenReturn(List.of(enrollment));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(20L)).thenReturn(List.of(a1, a2));
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(20L)).thenReturn(List.of(result));
        when(timetableEntryRepository.findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
                "Computer Science", 5)).thenReturn(List.of(tt));

        StudentAcademicDashboardDto overview = academicService.getStudentAcademicOverview(studentAuth);

        assertThat(overview.getTotalClasses()).isEqualTo(2);
        assertThat(overview.getAttendedClasses()).isEqualTo(1);
        assertThat(overview.getAbsentClasses()).isEqualTo(1);
        assertThat(overview.getOverallAttendancePercentage()).isEqualTo(50.0);
        assertThat(overview.getSubjectAttendance()).hasSize(1);
        assertThat(overview.getSubjectAttendance().get(0).getSubjectCode()).isEqualTo("CS501");
        assertThat(overview.getMarksAndResults()).hasSize(1);
        assertThat(overview.getMarksAndResults().get(0).getInternalMarks()).isEqualTo(26.0);
        assertThat(overview.getMarksAndResults().get(0).getExternalMarks()).isEqualTo(58.0);
        assertThat(overview.getTimetable()).hasSize(1);
    }

    @Test
    void createSubjectValidatesDepartmentIdActiveAndRoleScope() {
        Authentication globalAuth = auth("global_admin", "ROLE_ADMIN");
        Authentication hodAuth = auth("cse_hod", "ROLE_ADMIN");
        when(userRepository.findByUsername("cse_hod"))
                .thenReturn(Optional.of(buildUser(2L, "cse_hod", Role.ADMIN, "Computer Science")));

        AcademicDepartment inactiveDept = new AcademicDepartment();
        ReflectionTestUtils.setField(inactiveDept, "id", 99L);
        inactiveDept.setCode("ARC");
        inactiveDept.setName("Architecture");
        inactiveDept.setActive(false);

        AcademicDepartment eceDept = new AcademicDepartment();
        ReflectionTestUtils.setField(eceDept, "id", 88L);
        eceDept.setCode("ECE");
        eceDept.setName("Electronics");
        eceDept.setActive(true);

        when(departmentRepository.findById(999L)).thenReturn(Optional.empty());
        when(departmentRepository.findById(99L)).thenReturn(Optional.of(inactiveDept));
        when(departmentRepository.findById(88L)).thenReturn(Optional.of(eceDept));

        SubjectDto missingDept = new SubjectDto();
        missingDept.setSubjectCode("CS101");
        missingDept.setSubjectName("Intro CS");
        missingDept.setDepartmentId(999L);
        missingDept.setSemester(1);
        assertThatThrownBy(() -> academicService.createSubject(missingDept, globalAuth))
                .isInstanceOf(ResourceNotFoundException.class);

        SubjectDto inactiveReq = new SubjectDto();
        inactiveReq.setSubjectCode("AR101");
        inactiveReq.setSubjectName("Design");
        inactiveReq.setDepartmentId(99L);
        inactiveReq.setSemester(1);
        assertThatThrownBy(() -> academicService.createSubject(inactiveReq, globalAuth))
                .isInstanceOf(BadRequestException.class);

        SubjectDto crossDeptReq = new SubjectDto();
        crossDeptReq.setSubjectCode("EC201");
        crossDeptReq.setSubjectName("Circuits");
        crossDeptReq.setDepartmentId(88L);
        crossDeptReq.setSemester(2);
        assertThatThrownBy(() -> academicService.createSubject(crossDeptReq, hodAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    private Authentication auth(String username, String role) {
        return new UsernamePasswordAuthenticationToken(username, null, List.of(new SimpleGrantedAuthority(role)));
    }

    private User buildUser(Long id, String username, Role role, String department) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setUsername(username);
        u.setRole(role);
        u.setDepartment(department);
        u.setEnabled(true);
        return u;
    }

    private Student buildStudent(Long id, String roll, String name, String dept, int sem, String sec, User user) {
        Student s = new Student();
        ReflectionTestUtils.setField(s, "id", id);
        s.setRollNumber(roll);
        s.setName(name);
        s.setDepartment(dept);
        s.setSemester(sem);
        s.setSection(sec);
        s.setEmail(roll.toLowerCase() + "@smartcampus.edu");
        s.setJoiningDate(LocalDate.of(2024, 8, 1));
        s.setUser(user);
        return s;
    }

    private Faculty buildFaculty(Long id, String code, String name, String dept, FacultyStatus status) {
        Faculty f = new Faculty();
        ReflectionTestUtils.setField(f, "id", id);
        f.setFacultyId(code);
        f.setName(name);
        f.setDepartment(dept);
        f.setEmail(code.toLowerCase() + "@smartcampus.edu");
        f.setDesignation("Professor");
        f.setStatus(status);
        return f;
    }

    private Subject buildSubject(Long id, String code, String name, String dept, int sem, int maxInt, int maxExt) {
        Subject s = new Subject();
        ReflectionTestUtils.setField(s, "id", id);
        s.setSubjectCode(code);
        s.setSubjectName(name);
        s.setDepartment(dept);
        s.setSemester(sem);
        s.setMaxInternalMarks(maxInt);
        s.setMaxExternalMarks(maxExt);
        s.setActive(true);
        return s;
    }
}
