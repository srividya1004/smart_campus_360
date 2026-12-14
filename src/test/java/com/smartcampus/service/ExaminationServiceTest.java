package com.smartcampus.service;

import com.smartcampus.dto.ExaminationDto;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.StudentRepository;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExaminationServiceTest {

    @Mock
    private ExaminationRepository examinationRepository;

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private FacultySubjectAssignmentRepository assignmentRepository;

    @InjectMocks
    private ExaminationService examinationService;

    @Test
    void createExaminationSavesValidExam() {
        ExaminationDto dto = buildDto("Mid-Term", "DBMS", "Computer Science", 3, 100, 40);
        when(examinationRepository.existsByExamNameIgnoreCaseAndSubjectIgnoreCaseAndDepartmentIgnoreCaseAndSemesterAndExamDate(
                "Mid-Term", "DBMS", "Computer Science", 3, dto.getExamDate())).thenReturn(false);
        when(examinationRepository.save(any(Examination.class))).thenAnswer(inv -> {
            Examination saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        ExaminationDto created = examinationService.createExamination(dto);

        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getPassingMarks()).isEqualTo(40);
    }

    @Test
    void createExaminationRejectsInvalidMarksAndTime() {
        ExaminationDto badMarks = buildDto("Mid-Term", "DBMS", "Computer Science", 3, 50, 60);
        assertThatThrownBy(() -> examinationService.createExamination(badMarks))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Passing marks");

        ExaminationDto badTime = buildDto("Mid-Term", "DBMS", "Computer Science", 3, 100, 40);
        badTime.setStartTime(LocalTime.of(12, 0));
        badTime.setEndTime(LocalTime.of(10, 0));
        assertThatThrownBy(() -> examinationService.createExamination(badTime))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("end time");
    }

    @Test
    void deleteExaminationBlockedWhenResultsExist() {
        when(examinationRepository.existsById(1L)).thenReturn(true);
        when(examResultRepository.existsByExaminationId(1L)).thenReturn(true);

        assertThatThrownBy(() -> examinationService.deleteExamination(1L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void deleteExaminationSucceedsWhenUnused() {
        when(examinationRepository.existsById(2L)).thenReturn(true);
        when(examResultRepository.existsByExaminationId(2L)).thenReturn(false);

        examinationService.deleteExamination(2L);

        verify(examinationRepository).deleteById(2L);
    }

    @Test
    void facultySeesRelevantExamsAndStudentSeesDepartmentSemesterExams() {
        Examination csExam = buildExam(1L, "Mid-Term", "DBMS", "Computer Science", 3);
        Examination mechExam = buildExam(2L, "Mid-Term", "Thermodynamics", "Mechanical", 5);

        Authentication facultyAuth = new UsernamePasswordAuthenticationToken(
                "meera", null, List.of(new SimpleGrantedAuthority("ROLE_FACULTY")));
        User facultyUser = new User();
        facultyUser.setUsername("meera");
        facultyUser.setEmail("meera@smartcampus.edu");
        facultyUser.setRole(Role.FACULTY);

        Faculty faculty = new Faculty();
        ReflectionTestUtils.setField(faculty, "id", 1L);
        faculty.setDepartment("Computer Science");

        com.smartcampus.entity.Subject dbmsSubject = new com.smartcampus.entity.Subject();
        ReflectionTestUtils.setField(dbmsSubject, "id", 100L);
        dbmsSubject.setSubjectName("DBMS");
        dbmsSubject.setDepartment("Computer Science");
        com.smartcampus.entity.FacultySubjectAssignment assignment = new com.smartcampus.entity.FacultySubjectAssignment();
        assignment.setFaculty(faculty);
        assignment.setSubject(dbmsSubject);

        when(userRepository.findByUsername("meera")).thenReturn(Optional.of(facultyUser));
        when(facultyRepository.findByEmailIgnoreCase("meera@smartcampus.edu")).thenReturn(Optional.of(faculty));
        when(assignmentRepository.findByFacultyIdOrderByIdAsc(1L)).thenReturn(List.of(assignment));
        when(examinationRepository.findAllByOrderByExamDateAscStartTimeAsc()).thenReturn(List.of(csExam, mechExam));
        when(examinationRepository.findById(2L)).thenReturn(Optional.of(mechExam));

        List<ExaminationDto> facultyVisible = examinationService.getExaminations(facultyAuth, null, null);
        assertThat(facultyVisible).hasSize(1);
        assertThat(facultyVisible.get(0).getSubject()).isEqualTo("DBMS");
        assertThatThrownBy(() -> examinationService.getExaminationById(2L, facultyAuth))
                .isInstanceOf(AccessDeniedException.class);

        Authentication studentAuth = new UsernamePasswordAuthenticationToken(
                "aarav", null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        User studentUser = new User();
        studentUser.setUsername("aarav");
        studentUser.setEmail("aarav@smartcampus.edu");
        studentUser.setRole(Role.STUDENT);
        Student student = new Student();
        ReflectionTestUtils.setField(student, "id", 1L);
        student.setDepartment("Computer Science");
        student.setSemester(3);

        when(userRepository.findByUsername("aarav")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("aarav@smartcampus.edu")).thenReturn(Optional.of(student));
        when(examinationRepository.findByDepartmentIgnoreCaseAndSemesterOrderByExamDateAscStartTimeAsc(
                "Computer Science", 3)).thenReturn(List.of(csExam));

        assertThat(examinationService.getExaminations(studentAuth, null, null)).hasSize(1);
    }

    private ExaminationDto buildDto(String name, String subject, String dept, int sem, int max, int pass) {
        ExaminationDto dto = new ExaminationDto();
        dto.setExamName(name);
        dto.setSubject(subject);
        dto.setDepartment(dept);
        dto.setSemester(sem);
        dto.setExamDate(LocalDate.of(2026, 12, 20));
        dto.setStartTime(LocalTime.of(9, 30));
        dto.setEndTime(LocalTime.of(12, 30));
        dto.setMaximumMarks(max);
        dto.setPassingMarks(pass);
        return dto;
    }

    private Examination buildExam(Long id, String name, String subject, String dept, int sem) {
        Examination exam = new Examination();
        ReflectionTestUtils.setField(exam, "id", id);
        exam.setExamName(name);
        exam.setSubject(subject);
        exam.setDepartment(dept);
        exam.setSemester(sem);
        exam.setExamDate(LocalDate.of(2026, 12, 20));
        exam.setStartTime(LocalTime.of(9, 30));
        exam.setEndTime(LocalTime.of(12, 30));
        exam.setMaximumMarks(100);
        exam.setPassingMarks(40);
        return exam;
    }
}
