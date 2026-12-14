package com.smartcampus.service;

import com.smartcampus.dto.StudentDto;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.PlacementApplicationRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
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
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private FacultySubjectAssignmentRepository assignmentRepository;

    @Mock
    private StudentSubjectEnrollmentRepository enrollmentRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private PlacementApplicationRepository placementApplicationRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private StudentService studentService;

    @Test
    void getAllStudentsReturnsMappedDtos() {
        Student student = buildStudent("CS2026-001", "Aarav Patel", "aarav@example.edu");
        when(studentRepository.findAll(any(Sort.class))).thenReturn(List.of(student));

        List<StudentDto> result = studentService.getAllStudents();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRollNumber()).isEqualTo("CS2026-001");
        assertThat(result.get(0).getJoiningDate()).isEqualTo(LocalDate.of(2026, 8, 1));
    }

    @Test
    void getStudentByIdThrowsBadRequestWhenIdInvalid() {
        assertThatThrownBy(() -> studentService.getStudentById(0L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getStudentByIdThrowsNotFoundWhenMissing() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.getStudentById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createStudentNormalizesFieldsAndSaves() {
        StudentDto request = buildDto("  CS2026-002  ", "  Diya Rao ", " diya@example.edu ", "  ");
        request.setInitialPassword("StudentPass#123");
        when(studentRepository.existsByRollNumber("CS2026-002")).thenReturn(false);
        when(studentRepository.existsByEmail("diya@example.edu")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("diya@example.edu")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("cs2026-002")).thenReturn(false);
        when(passwordEncoder.encode("StudentPass#123")).thenReturn("$2a$10$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        StudentDto created = studentService.createStudent(request);

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(captor.capture());
        assertThat(captor.getValue().getRollNumber()).isEqualTo("CS2026-002");
        assertThat(captor.getValue().getName()).isEqualTo("Diya Rao");
        assertThat(captor.getValue().getEmail()).isEqualTo("diya@example.edu");
        assertThat(captor.getValue().getPhone()).isNull();
        assertThat(created.getDepartment()).isEqualTo("Computer Science");
        assertThat(created.getLoginUsername()).isEqualTo("cs2026-002");
    }

    @Test
    void createStudentThrowsConflictOnDuplicateRollNumber() {
        StudentDto request = buildDto("CS2026-001", "Aarav Patel", "aarav@example.edu", "9876543210");
        when(studentRepository.existsByRollNumber("CS2026-001")).thenReturn(true);

        assertThatThrownBy(() -> studentService.createStudent(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Roll number");
    }

    @Test
    void updateStudentThrowsConflictOnDuplicateEmail() {
        Student existing = buildStudent("CS2026-001", "Aarav Patel", "aarav@example.edu");
        StudentDto request = buildDto("CS2026-001", "Aarav Patel", "taken@example.edu", "9876543210");

        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.existsByRollNumberAndIdNot("CS2026-001", 1L)).thenReturn(false);
        when(studentRepository.existsByEmailAndIdNot("taken@example.edu", 1L)).thenReturn(true);

        assertThatThrownBy(() -> studentService.updateStudent(1L, request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email");
    }

    @Test
    void deleteStudentDeletesExistingRecord() {
        Student existing = buildStudent("CS2026-005", "Test", "test5@example.edu");
        when(studentRepository.findById(5L)).thenReturn(Optional.of(existing));

        studentService.deleteStudent(5L);

        verify(studentRepository).deleteById(5L);
    }

    @Test
    void deleteStudentThrowsNotFoundWhenMissing() {
        when(studentRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.deleteStudent(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createStudentLinksStudentUserByLoginUsername() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 3L);
        user.setUsername("student");
        user.setRole(Role.STUDENT);

        StudentDto request = buildDto("01", "Vidya", "vidya@example.edu", "9876543210");
        request.setLoginUsername("student");

        when(studentRepository.existsByRollNumber("01")).thenReturn(false);
        when(studentRepository.existsByEmail("vidya@example.edu")).thenReturn(false);
        when(userRepository.findByUsername("student")).thenReturn(Optional.of(user));
        when(studentRepository.existsByUserId(3L)).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        StudentDto created = studentService.createStudent(request);

        assertThat(created.getUserId()).isEqualTo(3L);
        assertThat(created.getLoginUsername()).isEqualTo("student");
    }

    @Test
    void createStudentRejectsLinkingNonStudentUserAccount() {
        User facultyUser = new User();
        ReflectionTestUtils.setField(facultyUser, "id", 2L);
        facultyUser.setUsername("faculty");
        facultyUser.setRole(Role.FACULTY);

        StudentDto request = buildDto("02", "Ravi", "ravi@example.edu", "9876543211");
        request.setLoginUsername("faculty");

        when(studentRepository.existsByRollNumber("02")).thenReturn(false);
        when(studentRepository.existsByEmail("ravi@example.edu")).thenReturn(false);
        when(userRepository.findByUsername("faculty")).thenReturn(Optional.of(facultyUser));

        assertThatThrownBy(() -> studentService.createStudent(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("STUDENT role");
    }

    @Test
    void departmentAdminOnlySeesOwnDepartmentAndCannotModifyOtherDepartmentStudents() {
        User hod = new User();
        hod.setUsername("hod_cs");
        hod.setRole(Role.ADMIN);
        hod.setDepartment("Computer Science");
        Authentication hodAuth = UsernamePasswordAuthenticationToken.authenticated(
                "hod_cs", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        Student csStudent = buildStudent("CS01", "Asha", "asha@smartcampus.edu");
        csStudent.setDepartment("Computer Science");
        Student eceStudent = buildStudent("EC01", "Vikram", "vikram@smartcampus.edu");
        eceStudent.setDepartment("Electronics");

        when(userRepository.findByUsername("hod_cs")).thenReturn(Optional.of(hod));
        when(studentRepository.findAll(any(Sort.class))).thenReturn(List.of(csStudent, eceStudent));

        List<StudentDto> visible = studentService.getAllStudents(hodAuth);
        assertThat(visible).hasSize(1);
        assertThat(visible.get(0).getRollNumber()).isEqualTo("CS01");

        StudentDto crossDeptCreate = buildDto("EC02", "Kiran", "kiran@smartcampus.edu", "9876543219");
        crossDeptCreate.setDepartment("Electronics");
        assertThatThrownBy(() -> studentService.createStudent(crossDeptCreate, hodAuth))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Department Admin");
    }

    @Test
    void globalAdminCanAccessAllDepartments() {
        User globalAdmin = new User();
        globalAdmin.setUsername("admin");
        globalAdmin.setRole(Role.ADMIN);
        globalAdmin.setDepartment(null);
        Authentication adminAuth = UsernamePasswordAuthenticationToken.authenticated(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        Student csStudent = buildStudent("CS01", "Asha", "asha@smartcampus.edu");
        csStudent.setDepartment("Computer Science");
        Student eceStudent = buildStudent("EC01", "Vikram", "vikram@smartcampus.edu");
        eceStudent.setDepartment("Electronics");

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(globalAdmin));
        when(studentRepository.findAll(any(Sort.class))).thenReturn(List.of(csStudent, eceStudent));

        assertThat(studentService.getAllStudents(adminAuth)).hasSize(2);
    }

    private Student buildStudent(String rollNumber, String name, String email) {
        Student student = new Student();
        student.setRollNumber(rollNumber);
        student.setName(name);
        student.setEmail(email);
        student.setPhone("9876543210");
        student.setDepartment("Computer Science");
        student.setSemester(3);
        student.setJoiningDate(LocalDate.of(2026, 8, 1));
        return student;
    }

    private StudentDto buildDto(String rollNumber, String name, String email, String phone) {
        StudentDto dto = new StudentDto();
        dto.setRollNumber(rollNumber);
        dto.setName(name);
        dto.setEmail(email);
        dto.setPhone(phone);
        dto.setDepartment("Computer Science");
        dto.setSemester(3);
        dto.setJoiningDate(LocalDate.of(2026, 8, 1));
        return dto;
    }
}
