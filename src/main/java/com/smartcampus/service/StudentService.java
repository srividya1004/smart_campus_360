package com.smartcampus.service;

import com.smartcampus.dto.StudentDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentSubjectEnrollment;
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
import com.smartcampus.security.AdminScopeHelper;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final StudentSubjectEnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExamResultRepository examResultRepository;
    private final PlacementApplicationRepository placementApplicationRepository;
    private final PasswordEncoder passwordEncoder;

    public StudentService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            FacultyRepository facultyRepository,
            FacultySubjectAssignmentRepository assignmentRepository,
            StudentSubjectEnrollmentRepository enrollmentRepository,
            AttendanceRepository attendanceRepository,
            ExamResultRepository examResultRepository,
            PlacementApplicationRepository placementApplicationRepository,
            PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.facultyRepository = facultyRepository;
        this.assignmentRepository = assignmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.examResultRepository = examResultRepository;
        this.placementApplicationRepository = placementApplicationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<StudentDto> getAllStudents() {
        return getAllStudents(null);
    }

    public List<StudentDto> getAllStudents(Authentication authentication) {
        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            Set<Long> assignedSubjectIds = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId())
                    .stream()
                    .map(a -> a.getSubject().getId())
                    .collect(Collectors.toSet());
            if (assignedSubjectIds.isEmpty()) {
                return List.of();
            }
            Map<Long, Student> enrolledStudents = new LinkedHashMap<>();
            for (Long subjectId : assignedSubjectIds) {
                for (StudentSubjectEnrollment enrollment : enrollmentRepository.findBySubjectIdOrderByIdAsc(subjectId)) {
                    Student student = enrollment.getStudent();
                    enrolledStudents.putIfAbsent(student.getId(), student);
                }
            }
            return enrolledStudents.values().stream()
                    .map(this::toDto)
                    .toList();
        }
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        return studentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .filter(student -> AdminScopeHelper.matchesDepartment(student.getDepartment(), restrictedDept))
                .map(this::toDto)
                .toList();
    }

    public StudentDto getMyProfile(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + username));
        Student student = studentRepository.findByUserId(user.getId())
                .or(() -> studentRepository.findByEmailIgnoreCase(user.getEmail()))
                .or(() -> studentRepository.findByRollNumberIgnoreCase(user.getUsername()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No student profile is linked to account '" + user.getEmail() + "'"));
        return toDto(student);
    }

    public StudentDto getStudentById(Long id) {
        return getStudentById(id, null);
    }

    public StudentDto getStudentById(Long id, Authentication authentication) {
        validateId(id);
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            boolean enrolledInAssignedSubject = assignments.stream()
                    .anyMatch(a -> enrollmentRepository.existsByStudentIdAndSubjectId(student.getId(), a.getSubject().getId()));
            if (!enrolledInAssignedSubject) {
                throw new AccessDeniedException("Faculty can view only students enrolled in their assigned subjects");
            }
            return toDto(student);
        }
        AdminScopeHelper.requireDepartmentAccess(student.getDepartment(), authentication, userRepository, "view students");
        return toDto(student);
    }

    @Transactional
    public StudentDto createStudent(StudentDto dto) {
        return createStudent(dto, null);
    }

    @Transactional
    public StudentDto createStudent(StudentDto dto, Authentication authentication) {
        String rollNumber = normalizeRequired(dto.getRollNumber());
        String email = normalizeRequired(dto.getEmail());
        String targetDepartment = normalizeRequired(dto.getDepartment());
        AdminScopeHelper.requireDepartmentAccess(targetDepartment, authentication, userRepository, "create students");

        if (studentRepository.existsByRollNumber(rollNumber)) {
            throw new ConflictException("Roll number already exists");
        }
        if (studentRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }

        User linkedUser = resolveOrCreateStudentUserOnCreate(dto, rollNumber, email, targetDepartment);

        Student entity = new Student();
        applyDtoToEntity(dto, entity, rollNumber, email);
        entity.setUser(linkedUser);
        Student saved = studentRepository.save(entity);
        return toDto(saved);
    }

    @Transactional
    public StudentDto updateStudent(Long id, StudentDto dto) {
        return updateStudent(id, dto, null);
    }

    @Transactional
    public StudentDto updateStudent(Long id, StudentDto dto, Authentication authentication) {
        validateId(id);
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "update students");
        AdminScopeHelper.requireDepartmentAccess(normalizeRequired(dto.getDepartment()), authentication, userRepository, "move students");

        String rollNumber = normalizeRequired(dto.getRollNumber());
        String email = normalizeRequired(dto.getEmail());

        if (studentRepository.existsByRollNumberAndIdNot(rollNumber, id)) {
            throw new ConflictException("Roll number already exists");
        }
        if (studentRepository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("Email already exists");
        }

        User linkedUser = resolveOrUpdateStudentUserOnUpdate(dto, existing, rollNumber, email);

        applyDtoToEntity(dto, existing, rollNumber, email);
        existing.setUser(linkedUser);
        Student saved = studentRepository.save(existing);
        return toDto(saved);
    }

    @Transactional
    public void deleteStudent(Long id) {
        deleteStudent(id, null);
    }

    @Transactional
    public void deleteStudent(Long id, Authentication authentication) {
        validateId(id);
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "delete students");

        if (attendanceRepository.existsByStudentId(id)) {
            throw new ConflictException("Cannot delete student with existing attendance records");
        }
        if (examResultRepository.existsByStudentId(id)) {
            throw new ConflictException("Cannot delete student with existing examination results");
        }
        if (enrollmentRepository.existsByStudentId(id)) {
            throw new ConflictException("Cannot delete student with existing subject enrollments");
        }
        if (placementApplicationRepository.existsByStudentId(id)) {
            throw new ConflictException("Cannot delete student with existing placement applications");
        }

        User linkedUser = existing.getUser();
        studentRepository.deleteById(id);
        if (linkedUser != null) {
            linkedUser.setEnabled(false);
            userRepository.save(linkedUser);
        }
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Student id must be a positive number");
        }
    }

    private void applyDtoToEntity(StudentDto dto, Student target, String rollNumber, String email) {
        target.setRollNumber(rollNumber);
        target.setName(normalizeRequired(dto.getName()));
        target.setEmail(email);
        target.setPhone(normalizeOptional(dto.getPhone()));
        target.setDepartment(normalizeRequired(dto.getDepartment()));
        target.setSemester(dto.getSemester());
        target.setSection(normalizeOptional(dto.getSection()));
        target.setJoiningDate(dto.getJoiningDate());
    }

    private StudentDto toDto(Student student) {
        StudentDto dto = new StudentDto();
        dto.setId(student.getId());
        dto.setRollNumber(student.getRollNumber());
        dto.setName(student.getName());
        dto.setEmail(student.getEmail());
        dto.setPhone(student.getPhone());
        dto.setDepartment(student.getDepartment());
        dto.setSemester(student.getSemester());
        dto.setSection(student.getSection());
        dto.setJoiningDate(student.getJoiningDate());
        if (student.getUser() != null) {
            dto.setUserId(student.getUser().getId());
            dto.setLoginUsername(student.getUser().getUsername());
        }
        return dto;
    }

    private User resolveOrCreateStudentUserOnCreate(
            StudentDto dto,
            String rollNumber,
            String email,
            String department) {
        if (dto.getUserId() != null) {
            validateId(dto.getUserId());
            User targetUser = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User account not found with id: " + dto.getUserId()));
            validateStudentAccountLink(targetUser, null);
            return targetUser;
        }

        String rawPassword = normalizeOptional(dto.getInitialPassword());
        String requestedUsername = normalizeOptional(dto.getLoginUsername());

        if (rawPassword == null && requestedUsername != null) {
            Optional<User> existingByUsername = userRepository.findByUsername(requestedUsername);
            if (existingByUsername.isPresent()) {
                validateStudentAccountLink(existingByUsername.get(), null);
                return existingByUsername.get();
            }
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already exists");
        }

        if (rawPassword == null || rawPassword.length() < 8 || rawPassword.length() > 100) {
            throw new BadRequestException("Initial password must be between 8 and 100 characters");
        }

        String username = resolveDefaultUsername(requestedUsername, rollNumber);
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username '" + username + "' already exists");
        }

        User studentUser = new User();
        studentUser.setUsername(username);
        studentUser.setEmail(email);
        studentUser.setFullName(normalizeRequired(dto.getName()));
        studentUser.setDepartment(department);
        studentUser.setRole(Role.STUDENT);
        studentUser.setEnabled(true);
        studentUser.setPassword(passwordEncoder.encode(rawPassword));
        return userRepository.save(studentUser);
    }

    private User resolveOrUpdateStudentUserOnUpdate(
            StudentDto dto,
            Student existing,
            String rollNumber,
            String email) {
        User linkedUser = existing.getUser();
        if (linkedUser != null) {
            if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, linkedUser.getId())) {
                throw new ConflictException("Email already exists");
            }
            String requestedUsername = normalizeOptional(dto.getLoginUsername());
            String oldAutoUsername = resolveDefaultUsername(null, existing.getRollNumber());
            String targetUsername;
            if (requestedUsername != null) {
                targetUsername = resolveDefaultUsername(requestedUsername, rollNumber);
            } else if (linkedUser.getUsername().equalsIgnoreCase(oldAutoUsername)) {
                targetUsername = resolveDefaultUsername(null, rollNumber);
            } else {
                targetUsername = linkedUser.getUsername();
            }

            if (!targetUsername.equalsIgnoreCase(linkedUser.getUsername())) {
                if (userRepository.existsByUsernameIgnoreCaseAndIdNot(targetUsername, linkedUser.getId())) {
                    throw new ConflictException("Username '" + targetUsername + "' already exists");
                }
                linkedUser.setUsername(targetUsername);
            }

            linkedUser.setEmail(email);
            linkedUser.setFullName(normalizeRequired(dto.getName()));
            linkedUser.setDepartment(normalizeRequired(dto.getDepartment()));
            String rawPassword = normalizeOptional(dto.getInitialPassword());
            if (rawPassword != null) {
                if (rawPassword.length() < 8 || rawPassword.length() > 100) {
                    throw new BadRequestException("Initial password must be between 8 and 100 characters");
                }
                linkedUser.setPassword(passwordEncoder.encode(rawPassword));
            }
            return userRepository.save(linkedUser);
        }

        if (dto.getUserId() != null) {
            validateId(dto.getUserId());
            User targetUser = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User account not found with id: " + dto.getUserId()));
            validateStudentAccountLink(targetUser, existing.getId());
            return targetUser;
        }

        String rawPassword = normalizeOptional(dto.getInitialPassword());
        if (rawPassword != null) {
            if (rawPassword.length() < 8 || rawPassword.length() > 100) {
                throw new BadRequestException("Initial password must be between 8 and 100 characters");
            }
            if (userRepository.existsByEmailIgnoreCase(email)) {
                throw new ConflictException("Email already exists");
            }
            String username = resolveDefaultUsername(dto.getLoginUsername(), rollNumber);
            if (userRepository.existsByUsernameIgnoreCase(username)) {
                throw new ConflictException("Username '" + username + "' already exists");
            }
            User studentUser = new User();
            studentUser.setUsername(username);
            studentUser.setEmail(email);
            studentUser.setFullName(normalizeRequired(dto.getName()));
            studentUser.setDepartment(normalizeRequired(dto.getDepartment()));
            studentUser.setRole(Role.STUDENT);
            studentUser.setEnabled(true);
            studentUser.setPassword(passwordEncoder.encode(rawPassword));
            return userRepository.save(studentUser);
        }

        String loginUsername = normalizeOptional(dto.getLoginUsername());
        if (loginUsername != null) {
            User targetUser = userRepository.findByUsername(loginUsername)
                    .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + loginUsername));
            validateStudentAccountLink(targetUser, existing.getId());
            return targetUser;
        }
        return null;
    }

    private String resolveDefaultUsername(String requestedUsername, String rollNumber) {
        String base = normalizeOptional(requestedUsername);
        if (base == null) {
            base = rollNumber;
        }
        String normalized = base.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        if (normalized.isEmpty() || normalized.length() > 80) {
            throw new BadRequestException("Username must be between 1 and 80 characters");
        }
        return normalized;
    }

    private void validateStudentAccountLink(User user, Long currentStudentId) {
        if (user.getRole() != Role.STUDENT) {
            throw new BadRequestException("Linked user account must have the STUDENT role");
        }
        if (isUserLinkedToOtherStudent(user.getId(), currentStudentId)) {
            throw new ConflictException("User account '" + user.getUsername() + "' is already linked to another student profile");
        }
    }

    private boolean isUserLinkedToOtherStudent(Long userId, Long currentStudentId) {
        if (userId == null) {
            return false;
        }
        return currentStudentId == null
                ? studentRepository.existsByUserId(userId)
                : studentRepository.existsByUserIdAndIdNot(userId, currentStudentId);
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
        return facultyRepository.findByUserId(user.getId())
                .or(() -> facultyRepository.findByEmailIgnoreCase(user.getEmail()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No faculty profile is linked to account '" + user.getEmail() + "'"));
    }
}
