package com.smartcampus.service;

import com.smartcampus.dto.StudentDto;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public StudentService(StudentRepository studentRepository, UserRepository userRepository) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    public List<StudentDto> getAllStudents() {
        return studentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toDto)
                .toList();
    }

    public StudentDto getStudentById(Long id) {
        validateId(id);
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        return toDto(student);
    }

    @Transactional
    public StudentDto createStudent(StudentDto dto) {
        String rollNumber = normalizeRequired(dto.getRollNumber());
        String email = normalizeRequired(dto.getEmail());

        if (studentRepository.existsByRollNumber(rollNumber)) {
            throw new ConflictException("Roll number already exists");
        }
        if (studentRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }

        Student entity = new Student();
        applyDtoToEntity(dto, entity, rollNumber, email);
        entity.setUser(resolveLinkedUserForSave(dto, null, rollNumber, email));
        Student saved = studentRepository.save(entity);
        return toDto(saved);
    }

    @Transactional
    public StudentDto updateStudent(Long id, StudentDto dto) {
        validateId(id);
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));

        String rollNumber = normalizeRequired(dto.getRollNumber());
        String email = normalizeRequired(dto.getEmail());

        if (studentRepository.existsByRollNumberAndIdNot(rollNumber, id)) {
            throw new ConflictException("Roll number already exists");
        }
        if (studentRepository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("Email already exists");
        }

        applyDtoToEntity(dto, existing, rollNumber, email);
        existing.setUser(resolveLinkedUserForSave(dto, existing, rollNumber, email));
        Student saved = studentRepository.save(existing);
        return toDto(saved);
    }

    @Transactional
    public void deleteStudent(Long id) {
        validateId(id);
        if (!studentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Student not found with id: " + id);
        }
        studentRepository.deleteById(id);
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
        dto.setJoiningDate(student.getJoiningDate());
        if (student.getUser() != null) {
            dto.setUserId(student.getUser().getId());
            dto.setLoginUsername(student.getUser().getUsername());
        }
        return dto;
    }

    private User resolveLinkedUserForSave(StudentDto dto, Student existing, String rollNumber, String email) {
        Long currentStudentId = existing != null ? existing.getId() : null;
        if (dto.getUserId() != null) {
            validateId(dto.getUserId());
            User targetUser = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User account not found with id: " + dto.getUserId()));
            validateStudentAccountLink(targetUser, currentStudentId);
            return targetUser;
        }

        String loginUsername = normalizeOptional(dto.getLoginUsername());
        if (loginUsername != null) {
            User targetUser = userRepository.findByUsername(loginUsername)
                    .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + loginUsername));
            validateStudentAccountLink(targetUser, currentStudentId);
            return targetUser;
        }

        if (existing != null && existing.getUser() != null) {
            return existing.getUser();
        }

        Optional<User> autoMatched = userRepository.findByEmail(email)
                .or(() -> userRepository.findByUsername(rollNumber));
        if (autoMatched.isPresent()) {
            User candidate = autoMatched.get();
            if (candidate.getRole() == Role.STUDENT && !isUserLinkedToOtherStudent(candidate.getId(), currentStudentId)) {
                return candidate;
            }
        }
        return null;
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
}
