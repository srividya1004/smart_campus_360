package com.smartcampus.service;

import com.smartcampus.dto.FacultyDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacultyServiceTest {

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @Mock
    private FacultySubjectAssignmentRepository assignmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private FacultyService facultyService;

    @Test
    void getAllFacultyReturnsMappedDtos() {
        Faculty faculty = buildFaculty("FAC-001", "Dr. Meera Nair", "meera@smartcampus.edu");
        when(facultyRepository.findAll(any(Sort.class))).thenReturn(List.of(faculty));

        List<FacultyDto> result = facultyService.getAllFaculty();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getFacultyId()).isEqualTo("FAC-001");
        assertThat(result.get(0).getStatus()).isEqualTo(FacultyStatus.ACTIVE);
    }

    @Test
    void getFacultyByIdThrowsBadRequestWhenIdInvalid() {
        assertThatThrownBy(() -> facultyService.getFacultyById(0L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getFacultyByIdThrowsNotFoundWhenMissing() {
        when(facultyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> facultyService.getFacultyById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createFacultyNormalizesFieldsAndSaves() {
        FacultyDto dto = buildDto("  FAC-002  ", "  Dr. Arjun Iyer ", " arjun@smartcampus.edu ", "  ");
        dto.setInitialPassword("FacultyPass#123");
        when(facultyRepository.existsByFacultyId("FAC-002")).thenReturn(false);
        when(facultyRepository.existsByEmail("arjun@smartcampus.edu")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("arjun@smartcampus.edu")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("fac-002")).thenReturn(false);
        when(passwordEncoder.encode("FacultyPass#123")).thenReturn("$2a$10$encodedHash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(facultyRepository.save(any(Faculty.class))).thenAnswer(inv -> inv.getArgument(0));

        FacultyDto created = facultyService.createFaculty(dto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getUsername()).isEqualTo("fac-002");
        assertThat(userCaptor.getValue().getRole()).isEqualTo(Role.FACULTY);
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("$2a$10$encodedHash");
        assertThat(userCaptor.getValue().isEnabled()).isTrue();

        ArgumentCaptor<Faculty> captor = ArgumentCaptor.forClass(Faculty.class);
        verify(facultyRepository).save(captor.capture());
        assertThat(captor.getValue().getFacultyId()).isEqualTo("FAC-002");
        assertThat(captor.getValue().getName()).isEqualTo("Dr. Arjun Iyer");
        assertThat(captor.getValue().getEmail()).isEqualTo("arjun@smartcampus.edu");
        assertThat(captor.getValue().getPhone()).isNull();
        assertThat(created.getUsername()).isEqualTo("fac-002");
        assertThat(created.getDesignation()).isEqualTo("Associate Professor");
    }

    @Test
    void createFacultyThrowsConflictOnDuplicateUsername() {
        FacultyDto dto = buildDto("F006", "Dr. New", "f006@smartcampus.edu", "9876543210");
        dto.setInitialPassword("FacultyPass#123");
        when(facultyRepository.existsByFacultyId("F006")).thenReturn(false);
        when(facultyRepository.existsByEmail("f006@smartcampus.edu")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("f006@smartcampus.edu")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("f006")).thenReturn(true);

        assertThatThrownBy(() -> facultyService.createFaculty(dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Username");
    }

    @Test
    void createFacultyThrowsConflictOnDuplicateFacultyId() {
        FacultyDto dto = buildDto("FAC-001", "Dr. Meera Nair", "meera@smartcampus.edu", "9876543210");
        when(facultyRepository.existsByFacultyId("FAC-001")).thenReturn(true);

        assertThatThrownBy(() -> facultyService.createFaculty(dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Faculty ID");
    }

    @Test
    void updateFacultyThrowsConflictOnDuplicateEmail() {
        Faculty existing = buildFaculty("FAC-001", "Dr. Meera Nair", "meera@smartcampus.edu");
        FacultyDto dto = buildDto("FAC-001", "Dr. Meera Nair", "taken@smartcampus.edu", "9876543210");

        when(facultyRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(facultyRepository.existsByFacultyIdAndIdNot("FAC-001", 1L)).thenReturn(false);
        when(facultyRepository.existsByEmailAndIdNot("taken@smartcampus.edu", 1L)).thenReturn(true);

        assertThatThrownBy(() -> facultyService.updateFaculty(1L, dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email");
    }

    @Test
    void deleteFacultyBlocksWhenAttendanceRecordsExist() {
        when(facultyRepository.findById(1L)).thenReturn(Optional.of(buildFaculty("FAC-001", "Dr. Meera", "meera@smartcampus.edu")));
        when(attendanceRepository.existsByFacultyId(1L)).thenReturn(true);

        assertThatThrownBy(() -> facultyService.deleteFaculty(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("attendance");
    }

    @Test
    void deleteFacultyDeletesUnreferencedFaculty() {
        when(facultyRepository.findById(2L)).thenReturn(Optional.of(buildFaculty("FAC-002", "Dr. Arjun", "arjun@smartcampus.edu")));
        when(attendanceRepository.existsByFacultyId(2L)).thenReturn(false);
        when(timetableEntryRepository.existsByFacultyId(2L)).thenReturn(false);

        facultyService.deleteFaculty(2L);

        verify(facultyRepository).deleteById(2L);
    }

    @Test
    void departmentAdminOnlyViewsOwnDepartmentFaculty() {
        User hod = new User();
        hod.setUsername("hod_cs");
        hod.setRole(Role.ADMIN);
        hod.setDepartment("Computer Science");
        Authentication hodAuth = UsernamePasswordAuthenticationToken.authenticated(
                "hod_cs", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        Faculty csFaculty = buildFaculty("FAC-CS", "Dr. Meera", "meera@smartcampus.edu");
        csFaculty.setDepartment("Computer Science");
        Faculty meFaculty = buildFaculty("FAC-ME", "Dr. Rao", "rao@smartcampus.edu");
        meFaculty.setDepartment("Mechanical");

        when(userRepository.findByUsername("hod_cs")).thenReturn(Optional.of(hod));
        when(facultyRepository.findAll(any(Sort.class))).thenReturn(List.of(csFaculty, meFaculty));

        List<FacultyDto> visible = facultyService.getAllFaculty(hodAuth);
        assertThat(visible).hasSize(1);
        assertThat(visible.get(0).getFacultyId()).isEqualTo("FAC-CS");

        FacultyDto otherDept = buildDto("FAC-ME2", "Dr. Sen", "sen@smartcampus.edu", "9876543211");
        otherDept.setDepartment("Mechanical");
        assertThatThrownBy(() -> facultyService.createFaculty(otherDept, hodAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    private Faculty buildFaculty(String facultyId, String name, String email) {
        Faculty faculty = new Faculty();
        faculty.setFacultyId(facultyId);
        faculty.setName(name);
        faculty.setEmail(email);
        faculty.setPhone("9876543210");
        faculty.setDepartment("Computer Science");
        faculty.setDesignation("Professor");
        faculty.setJoiningDate(LocalDate.of(2024, 7, 15));
        faculty.setStatus(FacultyStatus.ACTIVE);
        return faculty;
    }

    private FacultyDto buildDto(String facultyId, String name, String email, String phone) {
        FacultyDto dto = new FacultyDto();
        dto.setFacultyId(facultyId);
        dto.setName(name);
        dto.setEmail(email);
        dto.setPhone(phone);
        dto.setDepartment("Computer Science");
        dto.setDesignation("Associate Professor");
        dto.setJoiningDate(LocalDate.of(2024, 7, 15));
        dto.setStatus(FacultyStatus.ACTIVE);
        return dto;
    }
}
