package com.smartcampus.service;

import com.smartcampus.dto.ExamResultDto;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamResultServiceTest {

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private ExaminationRepository examinationRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FacultySubjectAssignmentRepository assignmentRepository;

    @Mock
    private StudentSubjectEnrollmentRepository enrollmentRepository;

    @InjectMocks
    private ExamResultService examResultService;

    @Test
    void enterMarksCalculatesPercentageAndPassFailStatus() {
        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        Examination exam = buildExam(1L, "Computer Science", "DBMS", 80, 32);
        Student student = buildStudent(10L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");

        when(examinationRepository.findById(1L)).thenReturn(Optional.of(exam));
        when(studentRepository.findById(10L)).thenReturn(Optional.of(student));
        when(examResultRepository.existsByExaminationIdAndStudentId(1L, 10L)).thenReturn(false);
        when(examResultRepository.save(any(ExamResult.class))).thenAnswer(inv -> {
            ExamResult saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 50L);
            return saved;
        });

        ExamResultDto passReq = buildDto(1L, 10L, 60.0);
        ExamResultDto passRes = examResultService.enterMarks(passReq, adminAuth);
        assertThat(passRes.getPercentage()).isEqualTo(75.0);
        assertThat(passRes.getResultStatus()).isEqualTo(ResultStatus.PASS);
        assertThat(passRes.getEnteredBy()).isEqualTo("admin");

        ExamResultDto failReq = buildDto(1L, 10L, 24.0);
        ExamResultDto failRes = examResultService.enterMarks(failReq, adminAuth);
        assertThat(failRes.getPercentage()).isEqualTo(30.0);
        assertThat(failRes.getResultStatus()).isEqualTo(ResultStatus.FAIL);
    }

    @Test
    void enterMarksRejectsOutOfBoundsAndDuplicate() {
        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Examination exam = buildExam(1L, "Computer Science", "DBMS", 100, 40);
        Student student = buildStudent(10L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");

        when(examinationRepository.findById(1L)).thenReturn(Optional.of(exam));
        when(studentRepository.findById(10L)).thenReturn(Optional.of(student));

        assertThatThrownBy(() -> examResultService.enterMarks(buildDto(1L, 10L, 120.0), adminAuth))
                .isInstanceOf(BadRequestException.class);

        when(examResultRepository.existsByExaminationIdAndStudentId(1L, 10L)).thenReturn(true);
        assertThatThrownBy(() -> examResultService.enterMarks(buildDto(1L, 10L, 70.0), adminAuth))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void facultyCannotEnterMarksForUnpermittedExam() {
        Authentication facultyAuth = new UsernamePasswordAuthenticationToken(
                "meera", null, List.of(new SimpleGrantedAuthority("ROLE_FACULTY")));
        User facultyUser = new User();
        facultyUser.setUsername("meera");
        facultyUser.setEmail("meera@smartcampus.edu");
        facultyUser.setRole(Role.FACULTY);

        Faculty faculty = new Faculty();
        ReflectionTestUtils.setField(faculty, "id", 1L);
        faculty.setDepartment("Computer Science");

        Examination mechExam = buildExam(2L, "Mechanical", "Thermodynamics", 100, 40);
        Student student = buildStudent(10L, "ME2026-001", "Rohan", "rohan@smartcampus.edu");

        when(examinationRepository.findById(2L)).thenReturn(Optional.of(mechExam));
        when(studentRepository.findById(10L)).thenReturn(Optional.of(student));
        when(userRepository.findByUsername("meera")).thenReturn(Optional.of(facultyUser));
        when(facultyRepository.findByEmailIgnoreCase("meera@smartcampus.edu")).thenReturn(Optional.of(faculty));

        assertThatThrownBy(() -> examResultService.enterMarks(buildDto(2L, 10L, 75.0), facultyAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void studentCanViewOnlyOwnResults() {
        Authentication studentAuth = new UsernamePasswordAuthenticationToken(
                "aarav", null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        User studentUser = new User();
        studentUser.setUsername("aarav");
        studentUser.setEmail("aarav@smartcampus.edu");
        studentUser.setRole(Role.STUDENT);

        Student ownStudent = buildStudent(10L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");
        Student otherStudent = buildStudent(20L, "CS2026-002", "Other", "other@smartcampus.edu");
        Examination exam = buildExam(1L, "Computer Science", "DBMS", 100, 40);

        ExamResult ownResult = new ExamResult();
        ReflectionTestUtils.setField(ownResult, "id", 100L);
        ownResult.setExamination(exam);
        ownResult.setStudent(ownStudent);
        ownResult.setMarksObtained(82.0);
        ownResult.setPercentage(82.0);
        ownResult.setResultStatus(ResultStatus.PASS);

        ExamResult otherResult = new ExamResult();
        ReflectionTestUtils.setField(otherResult, "id", 200L);
        otherResult.setExamination(exam);
        otherResult.setStudent(otherStudent);
        otherResult.setMarksObtained(55.0);
        otherResult.setPercentage(55.0);
        otherResult.setResultStatus(ResultStatus.PASS);

        when(userRepository.findByUsername("aarav")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("aarav@smartcampus.edu")).thenReturn(Optional.of(ownStudent));
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(10L))
                .thenReturn(List.of(ownResult));
        when(examResultRepository.findWithDetailsById(200L)).thenReturn(Optional.of(otherResult));

        List<ExamResultDto> ownList = examResultService.getResults(studentAuth, null, null);
        assertThat(ownList).hasSize(1);
        assertThat(ownList.get(0).getResultStatus()).isEqualTo(ResultStatus.PASS);

        assertThatThrownBy(() -> examResultService.getResults(studentAuth, null, 20L))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> examResultService.getResultById(200L, studentAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void enterMarksValidatesInternalAndExternalBoundsAndComputesTotal() {
        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        Subject subject = new Subject();
        ReflectionTestUtils.setField(subject, "id", 15L);
        subject.setSubjectCode("CS501");
        subject.setSubjectName("DBMS");
        subject.setDepartment("Computer Science");
        subject.setSemester(5);
        subject.setMaxInternalMarks(30);
        subject.setMaxExternalMarks(70);

        Examination exam = buildExam(1L, "Computer Science", "DBMS", 100, 40);
        exam.setSubjectEntity(subject);
        Student student = buildStudent(10L, "CS2026-001", "Aarav Patel", "aarav@smartcampus.edu");

        when(examinationRepository.findById(1L)).thenReturn(Optional.of(exam));
        when(studentRepository.findById(10L)).thenReturn(Optional.of(student));
        when(examResultRepository.existsByExaminationIdAndStudentId(1L, 10L)).thenReturn(false);
        when(examResultRepository.save(any(ExamResult.class))).thenAnswer(inv -> {
            ExamResult saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 55L);
            return saved;
        });

        ExamResultDto validSplit = new ExamResultDto();
        validSplit.setExamId(1L);
        validSplit.setStudentId(10L);
        validSplit.setInternalMarks(25.0);
        validSplit.setExternalMarks(60.0);

        ExamResultDto saved = examResultService.enterMarks(validSplit, adminAuth);
        assertThat(saved.getInternalMarks()).isEqualTo(25.0);
        assertThat(saved.getExternalMarks()).isEqualTo(60.0);
        assertThat(saved.getMarksObtained()).isEqualTo(85.0);
        assertThat(saved.getPercentage()).isEqualTo(85.0);
        assertThat(saved.getResultStatus()).isEqualTo(ResultStatus.PASS);

        ExamResultDto overInternal = new ExamResultDto();
        overInternal.setExamId(1L);
        overInternal.setStudentId(10L);
        overInternal.setInternalMarks(35.0);
        overInternal.setExternalMarks(50.0);

        assertThatThrownBy(() -> examResultService.enterMarks(overInternal, adminAuth))
                .isInstanceOf(BadRequestException.class);
    }

    private Examination buildExam(Long id, String dept, String subject, int max, int pass) {
        Examination exam = new Examination();
        ReflectionTestUtils.setField(exam, "id", id);
        exam.setExamName("Mid-Term");
        exam.setDepartment(dept);
        exam.setSubject(subject);
        exam.setSemester(3);
        exam.setExamDate(LocalDate.of(2026, 12, 20));
        exam.setMaximumMarks(max);
        exam.setPassingMarks(pass);
        return exam;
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

    private ExamResultDto buildDto(Long examId, Long studentId, Double marks) {
        ExamResultDto dto = new ExamResultDto();
        dto.setExamId(examId);
        dto.setStudentId(studentId);
        dto.setMarksObtained(marks);
        return dto;
    }
}
