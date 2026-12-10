package com.smartcampus.service;

import com.smartcampus.dto.AttendanceDto;
import com.smartcampus.dto.AttendanceSummaryDto;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            UserRepository userRepository) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
    }

    public List<AttendanceDto> getAttendanceRecords(
            Authentication authentication,
            Long studentIdFilter,
            String subjectFilter,
            LocalDate dateFilter) {

        List<Attendance> records;
        if (isStudentUser(authentication)) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (studentIdFilter != null && !studentIdFilter.equals(ownStudent.getId())) {
                throw new AccessDeniedException("Students can view only their own attendance records");
            }
            records = attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(ownStudent.getId());
        } else if (studentIdFilter != null) {
            validateId(studentIdFilter, "Student id");
            records = attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(studentIdFilter);
        } else {
            records = attendanceRepository.findAllByOrderByAttendanceDateDescIdDesc();
        }

        String normalizedSubject = normalizeOptional(subjectFilter);
        return records.stream()
                .filter(record -> normalizedSubject == null
                        || record.getSubject().toLowerCase().contains(normalizedSubject.toLowerCase()))
                .filter(record -> dateFilter == null || dateFilter.equals(record.getAttendanceDate()))
                .map(this::toDto)
                .toList();
    }

    public AttendanceDto getAttendanceById(Long id, Authentication authentication) {
        validateId(id, "Attendance id");
        Attendance attendance = attendanceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with id: " + id));

        if (isStudentUser(authentication)) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (!attendance.getStudent().getId().equals(ownStudent.getId())) {
                throw new AccessDeniedException("Students can view only their own attendance records");
            }
        }
        return toDto(attendance);
    }

    @Transactional
    public AttendanceDto markAttendance(AttendanceDto dto) {
        String subject = normalizeRequired(dto.getSubject());
        Student student = findStudent(dto.getStudentId());
        Faculty faculty = findFaculty(dto.getFacultyId());

        if (faculty.getStatus() == FacultyStatus.INACTIVE) {
            throw new BadRequestException("Cannot mark attendance with an inactive faculty member");
        }

        if (attendanceRepository.existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(
                student.getId(), subject, dto.getDate())) {
            throw new ConflictException("Attendance already exists for this student, subject, and date");
        }

        Attendance entity = new Attendance();
        entity.setStudent(student);
        entity.setFaculty(faculty);
        entity.setAttendanceDate(dto.getDate());
        entity.setSubject(subject);
        entity.setStatus(dto.getStatus());

        return toDto(attendanceRepository.save(entity));
    }

    @Transactional
    public AttendanceDto updateAttendance(Long id, AttendanceDto dto) {
        validateId(id, "Attendance id");
        Attendance existing = attendanceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with id: " + id));

        String subject = normalizeRequired(dto.getSubject());
        Student student = findStudent(dto.getStudentId());
        Faculty faculty = findFaculty(dto.getFacultyId());

        if (faculty.getStatus() == FacultyStatus.INACTIVE) {
            throw new BadRequestException("Cannot mark attendance with an inactive faculty member");
        }

        if (attendanceRepository.existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDateAndIdNot(
                student.getId(), subject, dto.getDate(), id)) {
            throw new ConflictException("Attendance already exists for this student, subject, and date");
        }

        existing.setStudent(student);
        existing.setFaculty(faculty);
        existing.setAttendanceDate(dto.getDate());
        existing.setSubject(subject);
        existing.setStatus(dto.getStatus());

        return toDto(attendanceRepository.save(existing));
    }

    @Transactional
    public void deleteAttendance(Long id) {
        validateId(id, "Attendance id");
        if (!attendanceRepository.existsById(id)) {
            throw new ResourceNotFoundException("Attendance record not found with id: " + id);
        }
        attendanceRepository.deleteById(id);
    }

    public List<AttendanceSummaryDto> getAttendanceSummaries(
            Authentication authentication,
            Long studentIdFilter,
            String subjectFilter) {

        String normalizedSubject = normalizeOptional(subjectFilter);

        if (isStudentUser(authentication)) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (studentIdFilter != null && !studentIdFilter.equals(ownStudent.getId())) {
                throw new AccessDeniedException("Students can view only their own attendance summary");
            }
            List<Attendance> ownRecords = filterBySubject(
                    attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(ownStudent.getId()),
                    normalizedSubject
            );
            return List.of(buildSummary(ownStudent, ownRecords));
        }

        if (studentIdFilter != null) {
            validateId(studentIdFilter, "Student id");
            Student student = findStudent(studentIdFilter);
            List<Attendance> studentRecords = filterBySubject(
                    attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(studentIdFilter),
                    normalizedSubject
            );
            return List.of(buildSummary(student, studentRecords));
        }

        List<Student> students = studentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
        List<Attendance> allRecords = filterBySubject(
                attendanceRepository.findAllByOrderByAttendanceDateDescIdDesc(),
                normalizedSubject
        );

        Map<Long, List<Attendance>> byStudent = allRecords.stream()
                .collect(Collectors.groupingBy(record -> record.getStudent().getId()));

        return students.stream()
                .map(student -> buildSummary(student, byStudent.getOrDefault(student.getId(), List.of())))
                .toList();
    }

    private List<Attendance> filterBySubject(List<Attendance> records, String subjectFilter) {
        if (subjectFilter == null) {
            return records;
        }
        String lower = subjectFilter.toLowerCase();
        return records.stream()
                .filter(record -> record.getSubject().toLowerCase().contains(lower))
                .toList();
    }

    private AttendanceSummaryDto buildSummary(Student student, List<Attendance> records) {
        long total = records.size();
        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();

        double percentage = total == 0
                ? 0.0
                : Math.round(((present + late) * 10000.0) / total) / 100.0;

        return new AttendanceSummaryDto(
                student.getId(),
                student.getRollNumber(),
                student.getName(),
                student.getDepartment(),
                total,
                present,
                late,
                absent,
                percentage
        );
    }

    private boolean isStudentUser(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STUDENT".equals(authority.getAuthority()));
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

    private Student findStudent(Long studentId) {
        validateId(studentId, "Student id");
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));
    }

    private Faculty findFaculty(Long facultyId) {
        validateId(facultyId, "Faculty id");
        return facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + facultyId));
    }

    private void validateId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new BadRequestException(label + " must be a positive number");
        }
    }

    private AttendanceDto toDto(Attendance attendance) {
        AttendanceDto dto = new AttendanceDto();
        dto.setId(attendance.getId());
        dto.setStudentId(attendance.getStudent().getId());
        dto.setStudentName(attendance.getStudent().getName());
        dto.setStudentRollNumber(attendance.getStudent().getRollNumber());
        dto.setDate(attendance.getAttendanceDate());
        dto.setSubject(attendance.getSubject());
        dto.setFacultyId(attendance.getFaculty().getId());
        dto.setFacultyName(attendance.getFaculty().getName());
        dto.setFacultyCode(attendance.getFaculty().getFacultyId());
        dto.setStatus(attendance.getStatus());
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
