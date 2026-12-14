package com.smartcampus.service;

import com.smartcampus.dto.AttendanceDto;
import com.smartcampus.dto.AttendanceSummaryDto;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.FacultySubjectAssignment;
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
import com.smartcampus.security.AdminScopeHelper;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final StudentSubjectEnrollmentRepository enrollmentRepository;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository,
            FacultySubjectAssignmentRepository assignmentRepository,
            StudentSubjectEnrollmentRepository enrollmentRepository) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.assignmentRepository = assignmentRepository;
        this.enrollmentRepository = enrollmentRepository;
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
        } else if (isFacultyUser(authentication)) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            if (studentIdFilter != null) {
                validateId(studentIdFilter, "Student id");
                records = attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(studentIdFilter).stream()
                        .filter(record -> isFacultyRecordVisible(record, ownFaculty, assignments))
                        .toList();
            } else {
                records = attendanceRepository.findAllByOrderByAttendanceDateDescIdDesc().stream()
                        .filter(record -> isFacultyRecordVisible(record, ownFaculty, assignments))
                        .toList();
            }
        } else if (studentIdFilter != null) {
            validateId(studentIdFilter, "Student id");
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            if (restrictedDept.isPresent()) {
                Student targetStudent = findStudent(studentIdFilter);
                AdminScopeHelper.requireDepartmentAccess(targetStudent.getDepartment(), authentication, userRepository, "view attendance");
            }
            records = attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(studentIdFilter);
        } else {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            records = attendanceRepository.findAllByOrderByAttendanceDateDescIdDesc().stream()
                    .filter(record -> AdminScopeHelper.matchesDepartment(record.getStudent().getDepartment(), restrictedDept))
                    .toList();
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
        } else if (isFacultyUser(authentication)) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            if (!isFacultyRecordVisible(attendance, ownFaculty, assignments)) {
                throw new AccessDeniedException("Faculty can view only attendance records for their assigned subjects");
            }
        } else {
            AdminScopeHelper.requireDepartmentAccess(
                    attendance.getStudent().getDepartment(),
                    authentication,
                    userRepository,
                    "view attendance");
        }
        return toDto(attendance);
    }

    @Transactional
    public AttendanceDto markAttendance(AttendanceDto dto) {
        return markAttendance(dto, null);
    }

    @Transactional
    public AttendanceDto markAttendance(AttendanceDto dto, Authentication authentication) {
        Subject subjectEntity = resolveOptionalSubject(dto.getSubjectId());
        String subject = subjectEntity != null ? subjectEntity.getSubjectName() : normalizeRequired(dto.getSubject());
        String section = normalizeOptional(dto.getSection());
        Student student = findStudent(dto.getStudentId());
        AdminScopeHelper.requireDepartmentAccess(student.getDepartment(), authentication, userRepository, "mark attendance");
        Faculty faculty = findFaculty(dto.getFacultyId());

        if (faculty.getStatus() == FacultyStatus.INACTIVE) {
            throw new BadRequestException("Cannot mark attendance with an inactive faculty member");
        }

        if (isFacultyUser(authentication)) {
            enforceFacultySubjectAttendanceAccess(authentication, faculty, student, subjectEntity, subject, section);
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
        entity.setSubjectEntity(subjectEntity);
        entity.setSection(section != null ? section.toUpperCase() : normalizeOptional(student.getSection()));
        entity.setStatus(dto.getStatus());

        return toDto(attendanceRepository.save(entity));
    }

    @Transactional
    public AttendanceDto updateAttendance(Long id, AttendanceDto dto) {
        return updateAttendance(id, dto, null);
    }

    @Transactional
    public AttendanceDto updateAttendance(Long id, AttendanceDto dto, Authentication authentication) {
        validateId(id, "Attendance id");
        Attendance existing = attendanceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getStudent().getDepartment(), authentication, userRepository, "update attendance");

        Subject subjectEntity = resolveOptionalSubject(dto.getSubjectId());
        String subject = subjectEntity != null ? subjectEntity.getSubjectName() : normalizeRequired(dto.getSubject());
        String section = normalizeOptional(dto.getSection());
        Student student = findStudent(dto.getStudentId());
        AdminScopeHelper.requireDepartmentAccess(student.getDepartment(), authentication, userRepository, "reassign attendance");
        Faculty faculty = findFaculty(dto.getFacultyId());

        if (faculty.getStatus() == FacultyStatus.INACTIVE) {
            throw new BadRequestException("Cannot mark attendance with an inactive faculty member");
        }

        if (isFacultyUser(authentication)) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            if (!isFacultyRecordVisible(existing, ownFaculty, assignments)) {
                throw new AccessDeniedException("Faculty can edit only attendance records for their assigned subjects");
            }
            enforceFacultySubjectAttendanceAccess(authentication, faculty, student, subjectEntity, subject, section);
        }

        if (attendanceRepository.existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDateAndIdNot(
                student.getId(), subject, dto.getDate(), id)) {
            throw new ConflictException("Attendance already exists for this student, subject, and date");
        }

        existing.setStudent(student);
        existing.setFaculty(faculty);
        existing.setAttendanceDate(dto.getDate());
        existing.setSubject(subject);
        existing.setSubjectEntity(subjectEntity);
        existing.setSection(section != null ? section.toUpperCase() : normalizeOptional(student.getSection()));
        existing.setStatus(dto.getStatus());

        return toDto(attendanceRepository.save(existing));
    }

    @Transactional
    public void deleteAttendance(Long id) {
        deleteAttendance(id, null);
    }

    @Transactional
    public void deleteAttendance(Long id, Authentication authentication) {
        validateId(id, "Attendance id");
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        if (restrictedDept.isPresent()) {
            Attendance existing = attendanceRepository.findWithDetailsById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with id: " + id));
            AdminScopeHelper.requireDepartmentAccess(existing.getStudent().getDepartment(), authentication, userRepository, "delete attendance");
        } else if (!attendanceRepository.existsById(id)) {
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
            AdminScopeHelper.requireDepartmentAccess(student.getDepartment(), authentication, userRepository, "view attendance summaries");
            List<Attendance> studentRecords = filterBySubject(
                    attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(studentIdFilter),
                    normalizedSubject
            );
            return List.of(buildSummary(student, studentRecords));
        }

        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        List<Student> students = studentRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .filter(student -> AdminScopeHelper.matchesDepartment(student.getDepartment(), restrictedDept))
                .toList();
        List<Attendance> allRecords = filterBySubject(
                attendanceRepository.findAllByOrderByAttendanceDateDescIdDesc(),
                normalizedSubject
        ).stream()
                .filter(record -> AdminScopeHelper.matchesDepartment(record.getStudent().getDepartment(), restrictedDept))
                .toList();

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

    private boolean isFacultyUser(Authentication authentication) {
        return hasRole(authentication, "ROLE_FACULTY");
    }

    private boolean isStudentUser(Authentication authentication) {
        return hasRole(authentication, "ROLE_STUDENT");
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private void enforceFacultySubjectAttendanceAccess(
            Authentication authentication,
            Faculty targetFaculty,
            Student student,
            Subject subjectEntity,
            String subjectName,
            String section) {
        Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
        if (!targetFaculty.getId().equals(ownFaculty.getId())) {
            throw new AccessDeniedException("Faculty can only mark attendance under their own profile");
        }

        List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
        if (subjectEntity != null) {
            boolean assigned = assignments.stream().anyMatch(a ->
                    a.getSubject().getId().equals(subjectEntity.getId())
                            && (section == null || a.getSection().equalsIgnoreCase(section)));
            if (!assigned) {
                throw new AccessDeniedException("You are not assigned to teach the selected subject and section");
            }
            if (!enrollmentRepository.existsByStudentIdAndSubjectId(student.getId(), subjectEntity.getId())) {
                throw new BadRequestException("Selected student is not enrolled in this subject");
            }
            return;
        }

        boolean assignedByName = assignments.stream().anyMatch(a ->
                a.getSubject().getSubjectName().trim().equalsIgnoreCase(subjectName)
                        && (section == null || a.getSection().equalsIgnoreCase(section)));
        if (!assignedByName) {
            throw new AccessDeniedException("Faculty can mark or update attendance only for their assigned subjects");
        }
        Optional<FacultySubjectAssignment> matchedAssignment = assignments.stream()
                .filter(a -> a.getSubject().getSubjectName().trim().equalsIgnoreCase(subjectName))
                .findFirst();
        if (matchedAssignment.isPresent() && !enrollmentRepository.existsByStudentIdAndSubjectId(
                student.getId(), matchedAssignment.get().getSubject().getId())) {
            throw new BadRequestException("Selected student is not enrolled in this subject");
        }
    }

    private boolean isFacultyRecordVisible(
            Attendance record,
            Faculty ownFaculty,
            List<FacultySubjectAssignment> assignments) {
        if (record.getFaculty().getId().equals(ownFaculty.getId())) {
            return true;
        }
        return assignments.stream().anyMatch(a ->
                (record.getSubjectEntity() != null && record.getSubjectEntity().getId().equals(a.getSubject().getId()))
                        || record.getSubject().trim().equalsIgnoreCase(a.getSubject().getSubjectName().trim()));
    }

    private Subject resolveOptionalSubject(Long subjectId) {
        if (subjectId == null) {
            return null;
        }
        validateId(subjectId, "Subject id");
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + subjectId));
    }

    private Faculty resolveAuthenticatedFaculty(Authentication authentication) {
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + username));
        return facultyRepository.findByUserId(user.getId())
                .or(() -> facultyRepository.findByEmailIgnoreCase(user.getEmail()))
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
        dto.setSubjectId(attendance.getSubjectEntity() != null ? attendance.getSubjectEntity().getId() : null);
        dto.setSection(attendance.getSection());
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
