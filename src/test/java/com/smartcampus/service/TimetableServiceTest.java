package com.smartcampus.service;

import com.smartcampus.dto.TimetableEntryDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.StudentRepository;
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
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimetableServiceTest {

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TimetableService timetableService;

    @Test
    void createEntrySucceedsForConflictFreeBackToBackSlot() {
        Faculty faculty1 = buildFaculty(1L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        Faculty faculty2 = buildFaculty(2L, "FAC-002", "Prof. Kiran Rao", FacultyStatus.ACTIVE);

        TimetableEntry existing = buildEntry(
                10L, "Computer Science", 3, "A", "Algorithms", faculty1, "Room-101",
                DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));

        TimetableEntryDto request = buildDto(
                "Computer Science", 3, "A", "Operating Systems", 2L, "Room-101",
                DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));

        when(facultyRepository.findById(2L)).thenReturn(Optional.of(faculty2));
        when(timetableEntryRepository.findByDayOfWeek(DayOfWeek.MONDAY)).thenReturn(List.of(existing));
        when(timetableEntryRepository.save(any(TimetableEntry.class))).thenAnswer(inv -> {
            TimetableEntry saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });

        TimetableEntryDto created = timetableService.createEntry(request);

        assertThat(created.getId()).isEqualTo(11L);
        assertThat(created.getSubject()).isEqualTo("Operating Systems");
    }

    @Test
    void createEntryDetectsFacultyOverlapConflict() {
        Faculty faculty1 = buildFaculty(1L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        TimetableEntry existing = buildEntry(
                10L, "Computer Science", 3, "A", "Algorithms", faculty1, "Room-101",
                DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));

        TimetableEntryDto conflicting = buildDto(
                "Electronics", 5, "B", "Digital Logic", 1L, "Room-205",
                DayOfWeek.TUESDAY, LocalTime.of(9, 30), LocalTime.of(10, 30));

        when(facultyRepository.findById(1L)).thenReturn(Optional.of(faculty1));
        when(timetableEntryRepository.findByDayOfWeek(DayOfWeek.TUESDAY)).thenReturn(List.of(existing));

        assertThatThrownBy(() -> timetableService.createEntry(conflicting))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Faculty conflict");
    }

    @Test
    void createEntryDetectsClassroomOverlapConflict() {
        Faculty faculty1 = buildFaculty(1L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        Faculty faculty2 = buildFaculty(2L, "FAC-002", "Prof. Kiran Rao", FacultyStatus.ACTIVE);

        TimetableEntry existing = buildEntry(
                10L, "Computer Science", 3, "A", "Algorithms", faculty1, "Room-101",
                DayOfWeek.WEDNESDAY, LocalTime.of(11, 0), LocalTime.of(12, 0));

        TimetableEntryDto conflicting = buildDto(
                "Mechanical", 2, "B", "Thermodynamics", 2L, "room-101",
                DayOfWeek.WEDNESDAY, LocalTime.of(10, 30), LocalTime.of(11, 30));

        when(facultyRepository.findById(2L)).thenReturn(Optional.of(faculty2));
        when(timetableEntryRepository.findByDayOfWeek(DayOfWeek.WEDNESDAY)).thenReturn(List.of(existing));

        assertThatThrownBy(() -> timetableService.createEntry(conflicting))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Classroom conflict");
    }

    @Test
    void createEntryDetectsClassGroupOverlapConflict() {
        Faculty faculty1 = buildFaculty(1L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        Faculty faculty2 = buildFaculty(2L, "FAC-002", "Prof. Kiran Rao", FacultyStatus.ACTIVE);

        TimetableEntry existing = buildEntry(
                10L, "Computer Science", 3, "A", "Algorithms", faculty1, "Room-101",
                DayOfWeek.THURSDAY, LocalTime.of(14, 0), LocalTime.of(15, 0));

        TimetableEntryDto conflicting = buildDto(
                "computer science", 3, "a", "DBMS", 2L, "Room-202",
                DayOfWeek.THURSDAY, LocalTime.of(14, 15), LocalTime.of(14, 45));

        when(facultyRepository.findById(2L)).thenReturn(Optional.of(faculty2));
        when(timetableEntryRepository.findByDayOfWeek(DayOfWeek.THURSDAY)).thenReturn(List.of(existing));

        assertThatThrownBy(() -> timetableService.createEntry(conflicting))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Class schedule conflict");
    }

    @Test
    void updateEntryIgnoresSelfWhenCheckingConflicts() {
        Faculty faculty1 = buildFaculty(1L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        TimetableEntry existing = buildEntry(
                10L, "Computer Science", 3, "A", "Algorithms", faculty1, "Room-101",
                DayOfWeek.FRIDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));

        TimetableEntryDto updateDto = buildDto(
                "Computer Science", 3, "A", "Algorithms Lab", 1L, "Room-101",
                DayOfWeek.FRIDAY, LocalTime.of(9, 30), LocalTime.of(10, 30));

        when(timetableEntryRepository.findWithFacultyById(10L)).thenReturn(Optional.of(existing));
        when(facultyRepository.findById(1L)).thenReturn(Optional.of(faculty1));
        when(timetableEntryRepository.findByDayOfWeek(DayOfWeek.FRIDAY)).thenReturn(List.of(existing));
        when(timetableEntryRepository.save(existing)).thenReturn(existing);

        TimetableEntryDto updated = timetableService.updateEntry(10L, updateDto);

        assertThat(updated.getSubject()).isEqualTo("Algorithms Lab");
        assertThat(updated.getStartTime()).isEqualTo(LocalTime.of(9, 30));
    }

    @Test
    void createEntryRejectsInvalidTimeRangeAndInactiveFaculty() {
        TimetableEntryDto invalidTime = buildDto(
                "Computer Science", 3, "A", "Algorithms", 1L, "Room-101",
                DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(10, 0));

        assertThatThrownBy(() -> timetableService.createEntry(invalidTime))
                .isInstanceOf(BadRequestException.class);

        Faculty inactive = buildFaculty(2L, "FAC-002", "Prof. Kiran", FacultyStatus.INACTIVE);
        TimetableEntryDto inactiveReq = buildDto(
                "Computer Science", 3, "A", "Algorithms", 2L, "Room-101",
                DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));
        when(facultyRepository.findById(2L)).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> timetableService.createEntry(inactiveReq))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("inactive");
    }

    @Test
    void facultyAndStudentViewsAreScopedByRole() {
        Authentication facultyAuth = new UsernamePasswordAuthenticationToken(
                "meera", null, List.of(new SimpleGrantedAuthority("ROLE_FACULTY")));
        User facultyUser = new User();
        facultyUser.setUsername("meera");
        facultyUser.setEmail("meera@smartcampus.edu");
        facultyUser.setRole(Role.FACULTY);

        Faculty faculty1 = buildFaculty(1L, "FAC-001", "Dr. Meera Nair", FacultyStatus.ACTIVE);
        Faculty faculty2 = buildFaculty(2L, "FAC-002", "Prof. Kiran", FacultyStatus.ACTIVE);

        TimetableEntry ownEntry = buildEntry(
                10L, "Computer Science", 3, "A", "Algorithms", faculty1, "Room-101",
                DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));
        TimetableEntry otherEntry = buildEntry(
                20L, "Mechanical", 5, "B", "Fluid Mechanics", faculty2, "Room-205",
                DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));

        when(userRepository.findByUsername("meera")).thenReturn(Optional.of(facultyUser));
        when(facultyRepository.findByEmailIgnoreCase("meera@smartcampus.edu")).thenReturn(Optional.of(faculty1));
        when(timetableEntryRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(1L))
                .thenReturn(List.of(ownEntry));
        when(timetableEntryRepository.findWithFacultyById(20L)).thenReturn(Optional.of(otherEntry));

        assertThat(timetableService.getTimetable(facultyAuth, null, null, null, null)).hasSize(1);
        assertThatThrownBy(() -> timetableService.getTimetableById(20L, facultyAuth))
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
        when(timetableEntryRepository.findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
                "Computer Science", 3)).thenReturn(List.of(ownEntry));

        assertThat(timetableService.getTimetable(studentAuth, null, null, null, null)).hasSize(1);
        assertThatThrownBy(() -> timetableService.getTimetableById(20L, studentAuth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void deleteEntryDeletesWhenExists() {
        when(timetableEntryRepository.existsById(10L)).thenReturn(true);

        timetableService.deleteEntry(10L);

        verify(timetableEntryRepository).deleteById(10L);
    }

    private Faculty buildFaculty(Long id, String code, String name, FacultyStatus status) {
        Faculty faculty = new Faculty();
        ReflectionTestUtils.setField(faculty, "id", id);
        faculty.setFacultyId(code);
        faculty.setName(name);
        faculty.setEmail(code.toLowerCase() + "@smartcampus.edu");
        faculty.setDepartment("Computer Science");
        faculty.setDesignation("Professor");
        faculty.setStatus(status);
        return faculty;
    }

    private TimetableEntry buildEntry(
            Long id,
            String dept,
            Integer sem,
            String section,
            String subject,
            Faculty faculty,
            String room,
            DayOfWeek day,
            LocalTime start,
            LocalTime end) {
        TimetableEntry entry = new TimetableEntry();
        ReflectionTestUtils.setField(entry, "id", id);
        entry.setDepartment(dept);
        entry.setSemester(sem);
        entry.setSection(section);
        entry.setSubject(subject);
        entry.setFaculty(faculty);
        entry.setClassroom(room);
        entry.setDayOfWeek(day);
        entry.setStartTime(start);
        entry.setEndTime(end);
        return entry;
    }

    private TimetableEntryDto buildDto(
            String dept,
            Integer sem,
            String section,
            String subject,
            Long facultyId,
            String room,
            DayOfWeek day,
            LocalTime start,
            LocalTime end) {
        TimetableEntryDto dto = new TimetableEntryDto();
        dto.setDepartment(dept);
        dto.setSemester(sem);
        dto.setSection(section);
        dto.setSubject(subject);
        dto.setFacultyId(facultyId);
        dto.setClassroom(room);
        dto.setDayOfWeek(day);
        dto.setStartTime(start);
        dto.setEndTime(end);
        return dto;
    }
}
