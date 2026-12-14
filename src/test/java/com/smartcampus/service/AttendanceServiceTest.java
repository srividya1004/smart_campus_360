package com.smartcampus.service;

import com.smartcampus.dto.AttendanceDto;
import com.smartcampus.dto.AttendanceSummaryDto;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
import com.smartcampus.repository.SubjectRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private FacultySubjectAssignmentRepository assignmentRepository;

    @Mock
    private StudentSubjectEnrollmentRepository enrollmentRepository;

    @InjectMocks
    private AttendanceService attendanceService;

    @Test
    void markAttendanceSavesValidRecord() {
        Student student = buildStudent(1L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");
        Faculty faculty = buildFaculty(2L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        AttendanceDto dto = buildDto(1L, 2L, "Data Structures", AttendanceStatus.PRESENT);

        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(facultyRepository.findById(2L)).thenReturn(Optional.of(faculty));
        when(attendanceRepository.existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(
                1L, "Data Structures", dto.getDate())).thenReturn(false);
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> {
            Attendance saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });

        AttendanceDto result = attendanceService.markAttendance(dto);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getStudentRollNumber()).isEqualTo("CS2026-001");
        assertThat(result.getFacultyCode()).isEqualTo("FAC-001");
        assertThat(result.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
    }

    @Test
    void markAttendanceRejectsDuplicateForSameStudentSubjectAndDate() {
        Student student = buildStudent(1L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");
        Faculty faculty = buildFaculty(2L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        AttendanceDto dto = buildDto(1L, 2L, "Data Structures", AttendanceStatus.PRESENT);

        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(facultyRepository.findById(2L)).thenReturn(Optional.of(faculty));
        when(attendanceRepository.existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(
                1L, "Data Structures", dto.getDate())).thenReturn(true);

        assertThatThrownBy(() -> attendanceService.markAttendance(dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void markAttendanceRejectsInactiveFaculty() {
        Student student = buildStudent(1L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");
        Faculty faculty = buildFaculty(2L, "FAC-001", "Dr. Meera Nair", FacultyStatus.INACTIVE);
        AttendanceDto dto = buildDto(1L, 2L, "Data Structures", AttendanceStatus.PRESENT);

        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(facultyRepository.findById(2L)).thenReturn(Optional.of(faculty));

        assertThatThrownBy(() -> attendanceService.markAttendance(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("inactive");
    }

    @Test
    void studentUserCanViewOnlyOwnAttendanceAndSummaryPercentage() {
        Authentication studentAuth = new UsernamePasswordAuthenticationToken(
                "aarav", null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));

        User user = new User();
        user.setUsername("aarav");
        user.setEmail("aarav@smartcampus.edu");
        user.setRole(Role.STUDENT);

        Student ownStudent = buildStudent(1L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");
        Faculty faculty = buildFaculty(2L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);

        Attendance r1 = buildAttendance(10L, ownStudent, faculty, "DBMS", AttendanceStatus.PRESENT);
        Attendance r2 = buildAttendance(11L, ownStudent, faculty, "OS", AttendanceStatus.LATE);
        Attendance r3 = buildAttendance(12L, ownStudent, faculty, "CN", AttendanceStatus.ABSENT);

        when(userRepository.findByUsername("aarav")).thenReturn(Optional.of(user));
        when(studentRepository.findByEmailIgnoreCase("aarav@smartcampus.edu")).thenReturn(Optional.of(ownStudent));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(1L)).thenReturn(List.of(r1, r2, r3));

        List<AttendanceSummaryDto> summaries = attendanceService.getAttendanceSummaries(studentAuth, null, null);
        assertThat(summaries).hasSize(1);
        assertThat(summaries.get(0).getTotalClasses()).isEqualTo(3);
        assertThat(summaries.get(0).getPresentCount()).isEqualTo(1);
        assertThat(summaries.get(0).getLateCount()).isEqualTo(1);
        assertThat(summaries.get(0).getAbsentCount()).isEqualTo(1);
        assertThat(summaries.get(0).getAttendancePercentage()).isEqualTo(66.67);
    }

    @Test
    void studentUserCannotViewAnotherStudentsRecords() {
        Authentication studentAuth = new UsernamePasswordAuthenticationToken(
                "aarav", null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));

        User user = new User();
        user.setUsername("aarav");
        user.setEmail("aarav@smartcampus.edu");
        user.setRole(Role.STUDENT);

        Student ownStudent = buildStudent(1L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");
        Student otherStudent = buildStudent(99L, "CS2026-099", "Other Student", "other@smartcampus.edu");
        Faculty faculty = buildFaculty(2L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        Attendance otherRecord = buildAttendance(50L, otherStudent, faculty, "DBMS", AttendanceStatus.PRESENT);

        when(userRepository.findByUsername("aarav")).thenReturn(Optional.of(user));
        when(studentRepository.findByEmailIgnoreCase("aarav@smartcampus.edu")).thenReturn(Optional.of(ownStudent));
        when(attendanceRepository.findWithDetailsById(50L)).thenReturn(Optional.of(otherRecord));

        assertThatThrownBy(() -> attendanceService.getAttendanceRecords(studentAuth, 99L, null, null))
                .isInstanceOf(AccessDeniedException.class);

        assertThatThrownBy(() -> attendanceService.getAttendanceById(50L, studentAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void deleteAttendanceThrowsNotFoundWhenMissing() {
        when(attendanceRepository.existsById(77L)).thenReturn(false);

        assertThatThrownBy(() -> attendanceService.deleteAttendance(77L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteAttendanceDeletesExistingRecord() {
        when(attendanceRepository.existsById(77L)).thenReturn(true);

        attendanceService.deleteAttendance(77L);

        verify(attendanceRepository).deleteById(77L);
    }

    @Test
    void facultyCannotMarkAttendanceForUnassignedSubject() {
        Authentication facultyAuth = new UsernamePasswordAuthenticationToken(
                "meera", null, List.of(new SimpleGrantedAuthority("ROLE_FACULTY")));

        User facultyUser = new User();
        facultyUser.setUsername("meera");
        facultyUser.setEmail("fac-001@smartcampus.edu");
        facultyUser.setRole(Role.FACULTY);

        Student student = buildStudent(1L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");
        Faculty faculty = buildFaculty(2L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        Subject subject = new Subject();
        ReflectionTestUtils.setField(subject, "id", 8L);
        subject.setSubjectCode("CS501");
        subject.setSubjectName("DBMS");
        subject.setDepartment("Computer Science");
        subject.setSemester(5);

        AttendanceDto dto = buildDto(1L, 2L, "DBMS", AttendanceStatus.PRESENT);
        dto.setSubjectId(8L);
        dto.setSection("A");

        when(subjectRepository.findById(8L)).thenReturn(Optional.of(subject));
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(facultyRepository.findById(2L)).thenReturn(Optional.of(faculty));
        when(userRepository.findByUsername("meera")).thenReturn(Optional.of(facultyUser));
        when(facultyRepository.findByEmailIgnoreCase("fac-001@smartcampus.edu")).thenReturn(Optional.of(faculty));
        when(assignmentRepository.findByFacultyIdOrderByIdAsc(2L)).thenReturn(List.of());

        assertThatThrownBy(() -> attendanceService.markAttendance(dto, facultyAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    private Student buildStudent(Long id, String roll, String name, String email) {
        Student student = new Student();
        ReflectionTestUtils.setField(student, "id", id);
        student.setRollNumber(roll);
        student.setName(name);
        student.setEmail(email);
        student.setDepartment("Computer Science");
        student.setSemester(3);
        return student;
    }

    private Faculty buildFaculty(Long id, String facultyId, String name, FacultyStatus status) {
        Faculty faculty = new Faculty();
        ReflectionTestUtils.setField(faculty, "id", id);
        faculty.setFacultyId(facultyId);
        faculty.setName(name);
        faculty.setEmail(facultyId.toLowerCase() + "@smartcampus.edu");
        faculty.setDepartment("Computer Science");
        faculty.setDesignation("Professor");
        faculty.setStatus(status);
        return faculty;
    }

    private Attendance buildAttendance(Long id, Student student, Faculty faculty, String subject, AttendanceStatus status) {
        Attendance attendance = new Attendance();
        ReflectionTestUtils.setField(attendance, "id", id);
        attendance.setStudent(student);
        attendance.setFaculty(faculty);
        attendance.setAttendanceDate(LocalDate.of(2026, 12, 9));
        attendance.setSubject(subject);
        attendance.setStatus(status);
        return attendance;
    }

    private AttendanceDto buildDto(Long studentId, Long facultyId, String subject, AttendanceStatus status) {
        AttendanceDto dto = new AttendanceDto();
        dto.setStudentId(studentId);
        dto.setFacultyId(facultyId);
        dto.setDate(LocalDate.of(2026, 12, 9));
        dto.setSubject(subject);
        dto.setStatus(status);
        return dto;
    }
}
