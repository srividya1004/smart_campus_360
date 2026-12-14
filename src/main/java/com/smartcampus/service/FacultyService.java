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
import com.smartcampus.security.AdminScopeHelper;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final AttendanceRepository attendanceRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public FacultyService(
            FacultyRepository facultyRepository,
            AttendanceRepository attendanceRepository,
            TimetableEntryRepository timetableEntryRepository,
            FacultySubjectAssignmentRepository assignmentRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.facultyRepository = facultyRepository;
        this.attendanceRepository = attendanceRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<FacultyDto> getAllFaculty() {
        return getAllFaculty(null);
    }

    public List<FacultyDto> getAllFaculty(Authentication authentication) {
        if (hasRole(authentication, "ROLE_FACULTY")) {
            return List.of(getMyProfile(authentication));
        }
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        return facultyRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .filter(faculty -> AdminScopeHelper.matchesDepartment(faculty.getDepartment(), restrictedDept))
                .map(this::toDto)
                .toList();
    }

    public FacultyDto getMyProfile(Authentication authentication) {
        return toDto(resolveAuthenticatedFaculty(authentication));
    }

    public FacultyDto getFacultyById(Long id) {
        return getFacultyById(id, null);
    }

    public FacultyDto getFacultyById(Long id, Authentication authentication) {
        validateId(id);
        Faculty faculty = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + id));
        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            if (!faculty.getId().equals(ownFaculty.getId())) {
                throw new AccessDeniedException("Faculty can view only their own profile");
            }
            return toDto(faculty);
        }
        AdminScopeHelper.requireDepartmentAccess(faculty.getDepartment(), authentication, userRepository, "view faculty");
        return toDto(faculty);
    }

    @Transactional
    public FacultyDto createFaculty(FacultyDto dto) {
        return createFaculty(dto, null);
    }

    @Transactional
    public FacultyDto createFaculty(FacultyDto dto, Authentication authentication) {
        String facultyId = normalizeRequired(dto.getFacultyId());
        String email = normalizeRequired(dto.getEmail());
        String department = normalizeRequired(dto.getDepartment());
        AdminScopeHelper.requireDepartmentAccess(department, authentication, userRepository, "create faculty");

        if (facultyRepository.existsByFacultyId(facultyId)) {
            throw new ConflictException("Faculty ID already exists");
        }
        if (facultyRepository.existsByEmail(email) || userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already exists");
        }

        String rawPassword = normalizeOptional(dto.getInitialPassword());
        if (rawPassword == null || rawPassword.length() < 8 || rawPassword.length() > 100) {
            throw new BadRequestException("Initial password must be between 8 and 100 characters");
        }

        String username = resolveDefaultUsername(dto.getUsername(), facultyId);
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username '" + username + "' already exists");
        }

        FacultyStatus status = dto.getStatus() != null ? dto.getStatus() : FacultyStatus.ACTIVE;

        User facultyUser = new User();
        facultyUser.setUsername(username);
        facultyUser.setEmail(email);
        facultyUser.setFullName(normalizeRequired(dto.getName()));
        facultyUser.setDepartment(department);
        facultyUser.setRole(Role.FACULTY);
        facultyUser.setEnabled(status == FacultyStatus.ACTIVE);
        facultyUser.setPassword(passwordEncoder.encode(rawPassword));
        User savedUser = userRepository.save(facultyUser);

        Faculty entity = new Faculty();
        applyDtoToEntity(dto, entity, facultyId, email);
        entity.setUser(savedUser);
        return toDto(facultyRepository.save(entity));
    }

    @Transactional
    public FacultyDto updateFaculty(Long id, FacultyDto dto) {
        return updateFaculty(id, dto, null);
    }

    @Transactional
    public FacultyDto updateFaculty(Long id, FacultyDto dto, Authentication authentication) {
        validateId(id);
        Faculty existing = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "update faculty");
        AdminScopeHelper.requireDepartmentAccess(normalizeRequired(dto.getDepartment()), authentication, userRepository, "move faculty");

        String facultyId = normalizeRequired(dto.getFacultyId());
        String email = normalizeRequired(dto.getEmail());
        String oldEmail = existing.getEmail();

        if (facultyRepository.existsByFacultyIdAndIdNot(facultyId, id)) {
            throw new ConflictException("Faculty ID already exists");
        }
        if (facultyRepository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("Email already exists");
        }

        User linkedUser = existing.getUser() != null
                ? existing.getUser()
                : userRepository.findByEmailIgnoreCase(oldEmail).orElse(null);

        if (linkedUser != null && userRepository.existsByEmailIgnoreCaseAndIdNot(email, linkedUser.getId())) {
            throw new ConflictException("Email already exists");
        }
        if (linkedUser == null && userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already exists");
        }

        applyDtoToEntity(dto, existing, facultyId, email);

        if (linkedUser != null) {
            linkedUser.setEmail(email);
            linkedUser.setFullName(existing.getName());
            linkedUser.setDepartment(existing.getDepartment());
            linkedUser.setEnabled(existing.getStatus() == FacultyStatus.ACTIVE);
            String newPassword = normalizeOptional(dto.getInitialPassword());
            if (newPassword != null) {
                if (newPassword.length() < 8 || newPassword.length() > 100) {
                    throw new BadRequestException("Initial password must be between 8 and 100 characters");
                }
                linkedUser.setPassword(passwordEncoder.encode(newPassword));
            }
            existing.setUser(userRepository.save(linkedUser));
        }

        return toDto(facultyRepository.save(existing));
    }

    @Transactional
    public void deleteFaculty(Long id) {
        deleteFaculty(id, null);
    }

    @Transactional
    public void deleteFaculty(Long id, Authentication authentication) {
        validateId(id);
        Faculty existing = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "delete faculty");

        if (attendanceRepository.existsByFacultyId(id)) {
            throw new ConflictException("Cannot delete faculty member referenced by attendance records");
        }
        if (timetableEntryRepository.existsByFacultyId(id)) {
            throw new ConflictException("Cannot delete faculty member referenced by timetable entries");
        }
        if (assignmentRepository.existsByFacultyId(id)) {
            throw new ConflictException("Cannot delete faculty member with existing subject assignments");
        }
        User linkedUser = existing.getUser();
        facultyRepository.deleteById(id);
        if (linkedUser != null) {
            linkedUser.setEnabled(false);
            userRepository.save(linkedUser);
        }
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Faculty id must be a positive number");
        }
    }

    private void applyDtoToEntity(FacultyDto dto, Faculty target, String facultyId, String email) {
        target.setFacultyId(facultyId);
        target.setName(normalizeRequired(dto.getName()));
        target.setEmail(email);
        target.setPhone(normalizeOptional(dto.getPhone()));
        target.setDepartment(normalizeRequired(dto.getDepartment()));
        target.setDesignation(normalizeRequired(dto.getDesignation()));
        target.setJoiningDate(dto.getJoiningDate());
        target.setStatus(dto.getStatus() != null ? dto.getStatus() : FacultyStatus.ACTIVE);
    }

    private FacultyDto toDto(Faculty faculty) {
        FacultyDto dto = new FacultyDto();
        dto.setId(faculty.getId());
        dto.setFacultyId(faculty.getFacultyId());
        dto.setName(faculty.getName());
        dto.setEmail(faculty.getEmail());
        dto.setPhone(faculty.getPhone());
        dto.setDepartment(faculty.getDepartment());
        dto.setDesignation(faculty.getDesignation());
        dto.setJoiningDate(faculty.getJoiningDate());
        dto.setStatus(faculty.getStatus());
        User linkedUser = faculty.getUser();
        if (linkedUser != null) {
            dto.setUsername(linkedUser.getUsername());
            dto.setLoginAccountEnabled(linkedUser.isEnabled());
        }
        return dto;
    }

    private String resolveDefaultUsername(String requestedUsername, String facultyId) {
        String base = normalizeOptional(requestedUsername);
        if (base == null) {
            base = facultyId;
        }
        String normalized = base.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        if (normalized.isEmpty() || normalized.length() > 80) {
            throw new BadRequestException("Username must be between 1 and 80 characters");
        }
        return normalized;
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
        if (authentication == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + username));
        return facultyRepository.findByUserId(user.getId())
                .or(() -> facultyRepository.findByEmailIgnoreCase(user.getEmail()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No faculty profile is linked to account '" + user.getEmail() + "'"));
    }
}
