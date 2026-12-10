package com.smartcampus.service;

import com.smartcampus.dto.FacultyDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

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
        when(facultyRepository.existsByFacultyId("FAC-002")).thenReturn(false);
        when(facultyRepository.existsByEmail("arjun@smartcampus.edu")).thenReturn(false);
        when(facultyRepository.save(any(Faculty.class))).thenAnswer(inv -> inv.getArgument(0));

        FacultyDto created = facultyService.createFaculty(dto);

        ArgumentCaptor<Faculty> captor = ArgumentCaptor.forClass(Faculty.class);
        verify(facultyRepository).save(captor.capture());
        assertThat(captor.getValue().getFacultyId()).isEqualTo("FAC-002");
        assertThat(captor.getValue().getName()).isEqualTo("Dr. Arjun Iyer");
        assertThat(captor.getValue().getEmail()).isEqualTo("arjun@smartcampus.edu");
        assertThat(captor.getValue().getPhone()).isNull();
        assertThat(created.getDesignation()).isEqualTo("Associate Professor");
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
        when(facultyRepository.existsById(1L)).thenReturn(true);
        when(attendanceRepository.existsByFacultyId(1L)).thenReturn(true);

        assertThatThrownBy(() -> facultyService.deleteFaculty(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("attendance");
    }

    @Test
    void deleteFacultyDeletesUnreferencedFaculty() {
        when(facultyRepository.existsById(2L)).thenReturn(true);
        when(attendanceRepository.existsByFacultyId(2L)).thenReturn(false);
        when(timetableEntryRepository.existsByFacultyId(2L)).thenReturn(false);

        facultyService.deleteFaculty(2L);

        verify(facultyRepository).deleteById(2L);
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
