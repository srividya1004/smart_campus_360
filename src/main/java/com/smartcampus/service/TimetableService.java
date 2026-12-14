package com.smartcampus.service;

import com.smartcampus.dto.TimetableEntryDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import com.smartcampus.security.AdminScopeHelper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class TimetableService {

    private final TimetableEntryRepository timetableEntryRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public TimetableService(
            TimetableEntryRepository timetableEntryRepository,
            FacultyRepository facultyRepository,
            StudentRepository studentRepository,
            UserRepository userRepository) {
        this.timetableEntryRepository = timetableEntryRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    public List<TimetableEntryDto> getTimetable(
            Authentication authentication,
            String department,
            Integer semester,
            String section,
            DayOfWeek dayOfWeek) {

        List<TimetableEntry> entries;
        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            entries = timetableEntryRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(ownFaculty.getId());
        } else if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            entries = timetableEntryRepository.findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
                    ownStudent.getDepartment(),
                    ownStudent.getSemester()
            );
        } else {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            entries = timetableEntryRepository.findAllByOrderByDayOfWeekAscStartTimeAsc().stream()
                    .filter(entry -> AdminScopeHelper.matchesDepartment(entry.getDepartment(), restrictedDept))
                    .toList();
        }

        String deptFilter = normalizeOptional(department);
        String sectionFilter = normalizeOptional(section);

        return entries.stream()
                .filter(e -> deptFilter == null || e.getDepartment().equalsIgnoreCase(deptFilter))
                .filter(e -> semester == null || semester.equals(e.getSemester()))
                .filter(e -> sectionFilter == null || e.getSection().equalsIgnoreCase(sectionFilter))
                .filter(e -> dayOfWeek == null || dayOfWeek == e.getDayOfWeek())
                .map(this::toDto)
                .toList();
    }

    public TimetableEntryDto getTimetableById(Long id, Authentication authentication) {
        validateId(id, "Timetable id");
        TimetableEntry entry = timetableEntryRepository.findWithFacultyById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found with id: " + id));

        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            if (!entry.getFaculty().getId().equals(ownFaculty.getId())) {
                throw new AccessDeniedException("Faculty can view only their own timetable entries");
            }
        } else if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (!entry.getDepartment().equalsIgnoreCase(ownStudent.getDepartment())
                    || !entry.getSemester().equals(ownStudent.getSemester())) {
                throw new AccessDeniedException("Students can view only their department and semester timetable");
            }
        } else {
            AdminScopeHelper.requireDepartmentAccess(entry.getDepartment(), authentication, userRepository, "view timetable entries");
        }

        return toDto(entry);
    }

    @Transactional
    public TimetableEntryDto createEntry(TimetableEntryDto dto) {
        return createEntry(dto, null);
    }

    @Transactional
    public TimetableEntryDto createEntry(TimetableEntryDto dto, Authentication authentication) {
        validateTimeRange(dto.getStartTime(), dto.getEndTime());
        String department = normalizeRequired(dto.getDepartment());
        AdminScopeHelper.requireDepartmentAccess(department, authentication, userRepository, "create timetable entries");
        Faculty faculty = findActiveFaculty(dto.getFacultyId());

        String section = normalizeRequired(dto.getSection());
        String subject = normalizeRequired(dto.getSubject());
        String classroom = normalizeRequired(dto.getClassroom());

        checkConflicts(
                null,
                department,
                dto.getSemester(),
                section,
                faculty,
                classroom,
                dto.getDayOfWeek(),
                dto.getStartTime(),
                dto.getEndTime()
        );

        TimetableEntry entry = new TimetableEntry();
        applyFields(entry, department, dto.getSemester(), section, subject, faculty, classroom,
                dto.getDayOfWeek(), dto.getStartTime(), dto.getEndTime());

        return toDto(timetableEntryRepository.save(entry));
    }

    @Transactional
    public TimetableEntryDto updateEntry(Long id, TimetableEntryDto dto) {
        return updateEntry(id, dto, null);
    }

    @Transactional
    public TimetableEntryDto updateEntry(Long id, TimetableEntryDto dto, Authentication authentication) {
        validateId(id, "Timetable id");
        TimetableEntry existing = timetableEntryRepository.findWithFacultyById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "update timetable entries");

        validateTimeRange(dto.getStartTime(), dto.getEndTime());
        String department = normalizeRequired(dto.getDepartment());
        AdminScopeHelper.requireDepartmentAccess(department, authentication, userRepository, "move timetable entries");
        Faculty faculty = findActiveFaculty(dto.getFacultyId());

        String section = normalizeRequired(dto.getSection());
        String subject = normalizeRequired(dto.getSubject());
        String classroom = normalizeRequired(dto.getClassroom());

        checkConflicts(
                id,
                department,
                dto.getSemester(),
                section,
                faculty,
                classroom,
                dto.getDayOfWeek(),
                dto.getStartTime(),
                dto.getEndTime()
        );

        applyFields(existing, department, dto.getSemester(), section, subject, faculty, classroom,
                dto.getDayOfWeek(), dto.getStartTime(), dto.getEndTime());

        return toDto(timetableEntryRepository.save(existing));
    }

    @Transactional
    public void deleteEntry(Long id) {
        deleteEntry(id, null);
    }

    @Transactional
    public void deleteEntry(Long id, Authentication authentication) {
        validateId(id, "Timetable id");
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        if (restrictedDept.isPresent()) {
            TimetableEntry existing = timetableEntryRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found with id: " + id));
            AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "delete timetable entries");
        } else if (!timetableEntryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Timetable entry not found with id: " + id);
        }
        timetableEntryRepository.deleteById(id);
    }

    private void checkConflicts(
            Long excludeId,
            String department,
            Integer semester,
            String section,
            Faculty faculty,
            String classroom,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime) {

        List<TimetableEntry> sameDayEntries = timetableEntryRepository.findByDayOfWeek(dayOfWeek);
        List<String> conflicts = new ArrayList<>();

        for (TimetableEntry other : sameDayEntries) {
            if (excludeId != null && excludeId.equals(other.getId())) {
                continue;
            }
            if (!timesOverlap(startTime, endTime, other.getStartTime(), other.getEndTime())) {
                continue;
            }

            if (other.getFaculty().getId().equals(faculty.getId())) {
                conflicts.add(String.format(
                        "Faculty conflict: %s (%s) already teaches %s in %s from %s to %s on %s",
                        faculty.getName(),
                        faculty.getFacultyId(),
                        other.getSubject(),
                        other.getClassroom(),
                        other.getStartTime(),
                        other.getEndTime(),
                        dayOfWeek
                ));
            }

            if (other.getClassroom().equalsIgnoreCase(classroom)) {
                conflicts.add(String.format(
                        "Classroom conflict: Room %s is already booked for %s (%s Sem %d Sec %s) from %s to %s on %s",
                        classroom,
                        other.getSubject(),
                        other.getDepartment(),
                        other.getSemester(),
                        other.getSection(),
                        other.getStartTime(),
                        other.getEndTime(),
                        dayOfWeek
                ));
            }

            if (other.getDepartment().equalsIgnoreCase(department)
                    && other.getSemester().equals(semester)
                    && other.getSection().equalsIgnoreCase(section)) {
                conflicts.add(String.format(
                        "Class schedule conflict: %s Sem %d Section %s already has %s from %s to %s on %s",
                        department,
                        semester,
                        section,
                        other.getSubject(),
                        other.getStartTime(),
                        other.getEndTime(),
                        dayOfWeek
                ));
            }
        }

        if (!conflicts.isEmpty()) {
            throw new ConflictException(String.join(" | ", conflicts));
        }
    }

    private boolean timesOverlap(LocalTime startA, LocalTime endA, LocalTime startB, LocalTime endB) {
        return startA.isBefore(endB) && startB.isBefore(endA);
    }

    private void validateTimeRange(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new BadRequestException("End time must be after start time");
        }
    }

    private Faculty findActiveFaculty(Long facultyId) {
        validateId(facultyId, "Faculty id");
        Faculty faculty = facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + facultyId));
        if (faculty.getStatus() == FacultyStatus.INACTIVE) {
            throw new BadRequestException("Cannot assign an inactive faculty member to a timetable entry");
        }
        return faculty;
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private Faculty resolveAuthenticatedFaculty(Authentication authentication) {
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + username));
        return facultyRepository.findByEmailIgnoreCase(user.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No faculty profile is linked to account '" + user.getEmail() + "'"));
    }

    private Student resolveAuthenticatedStudent(Authentication authentication) {
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + username));
        return studentRepository.findByUserId(user.getId())
                .or(() -> studentRepository.findByEmailIgnoreCase(user.getEmail()))
                .or(() -> studentRepository.findByRollNumberIgnoreCase(user.getUsername()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No student profile is linked to account '" + user.getEmail() + "'"));
    }

    private void validateId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new BadRequestException(label + " must be a positive number");
        }
    }

    private void applyFields(
            TimetableEntry target,
            String department,
            Integer semester,
            String section,
            String subject,
            Faculty faculty,
            String classroom,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime) {
        target.setDepartment(department);
        target.setSemester(semester);
        target.setSection(section);
        target.setSubject(subject);
        target.setFaculty(faculty);
        target.setClassroom(classroom);
        target.setDayOfWeek(dayOfWeek);
        target.setStartTime(startTime);
        target.setEndTime(endTime);
    }

    private TimetableEntryDto toDto(TimetableEntry entry) {
        TimetableEntryDto dto = new TimetableEntryDto();
        dto.setId(entry.getId());
        dto.setDepartment(entry.getDepartment());
        dto.setSemester(entry.getSemester());
        dto.setSection(entry.getSection());
        dto.setSubject(entry.getSubject());
        dto.setFacultyId(entry.getFaculty().getId());
        dto.setFacultyName(entry.getFaculty().getName());
        dto.setFacultyCode(entry.getFaculty().getFacultyId());
        dto.setClassroom(entry.getClassroom());
        dto.setDayOfWeek(entry.getDayOfWeek());
        dto.setStartTime(entry.getStartTime());
        dto.setEndTime(entry.getEndTime());
        return dto;
    }

    private String normalizeRequired(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
