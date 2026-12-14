package com.smartcampus.service;

import com.smartcampus.dto.ExaminationDto;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.SubjectRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import com.smartcampus.security.AdminScopeHelper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ExaminationService {

    private final ExaminationRepository examinationRepository;
    private final ExamResultRepository examResultRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;

    public ExaminationService(
            ExaminationRepository examinationRepository,
            ExamResultRepository examResultRepository,
            TimetableEntryRepository timetableEntryRepository,
            FacultyRepository facultyRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository,
            FacultySubjectAssignmentRepository assignmentRepository) {
        this.examinationRepository = examinationRepository;
        this.examResultRepository = examResultRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.assignmentRepository = assignmentRepository;
    }

    public List<ExaminationDto> getExaminations(
            Authentication authentication,
            String departmentFilter,
            Integer semesterFilter) {

        List<Examination> exams;
        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            exams = examinationRepository.findByDepartmentIgnoreCaseAndSemesterOrderByExamDateAscStartTimeAsc(
                    ownStudent.getDepartment(),
                    ownStudent.getSemester()
            );
        } else if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            if (assignments.isEmpty()) {
                exams = List.of();
            } else {
                exams = examinationRepository.findAllByOrderByExamDateAscStartTimeAsc().stream()
                        .filter(exam -> matchesAssignedSubject(exam, assignments))
                        .toList();
            }
        } else {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            exams = examinationRepository.findAllByOrderByExamDateAscStartTimeAsc().stream()
                    .filter(exam -> AdminScopeHelper.matchesDepartment(exam.getDepartment(), restrictedDept))
                    .toList();
        }

        String deptFilter = normalizeOptional(departmentFilter);
        return exams.stream()
                .filter(e -> deptFilter == null || e.getDepartment().equalsIgnoreCase(deptFilter))
                .filter(e -> semesterFilter == null || semesterFilter.equals(e.getSemester()))
                .map(this::toDto)
                .toList();
    }

    public ExaminationDto getExaminationById(Long id, Authentication authentication) {
        validateId(id);
        Examination exam = examinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + id));

        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (!exam.getDepartment().equalsIgnoreCase(ownStudent.getDepartment())
                    || !exam.getSemester().equals(ownStudent.getSemester())) {
                throw new AccessDeniedException("Students can view only examinations for their department and semester");
            }
        } else if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            if (assignments.isEmpty() || !matchesAssignedSubject(exam, assignments)) {
                throw new AccessDeniedException("Faculty can view only examinations for their assigned subjects");
            }
        } else {
            AdminScopeHelper.requireDepartmentAccess(exam.getDepartment(), authentication, userRepository, "view examinations");
        }

        return toDto(exam);
    }

    @Transactional
    public ExaminationDto createExamination(ExaminationDto dto) {
        return createExamination(dto, null);
    }

    @Transactional
    public ExaminationDto createExamination(ExaminationDto dto, Authentication authentication) {
        validateExamDetails(dto.getStartTime(), dto.getEndTime(), dto.getMaximumMarks(), dto.getPassingMarks());

        Subject subjectEntity = resolveOptionalSubject(dto.getSubjectId());
        String examName = normalizeRequired(dto.getExamName());
        String subject = subjectEntity != null ? subjectEntity.getSubjectName() : normalizeRequired(dto.getSubject());
        String department = subjectEntity != null ? subjectEntity.getDepartment() : normalizeRequired(dto.getDepartment());
        Integer semester = subjectEntity != null && dto.getSemester() == null ? subjectEntity.getSemester() : dto.getSemester();
        AdminScopeHelper.requireDepartmentAccess(department, authentication, userRepository, "create examinations");

        if (examinationRepository.existsByExamNameIgnoreCaseAndSubjectIgnoreCaseAndDepartmentIgnoreCaseAndSemesterAndExamDate(
                examName, subject, department, semester, dto.getExamDate())) {
            throw new ConflictException("An examination with the same name, subject, department, semester, and date already exists");
        }

        Examination entity = new Examination();
        applyFields(entity, examName, subject, subjectEntity, department, semester, dto);
        return toDto(examinationRepository.save(entity));
    }

    @Transactional
    public ExaminationDto updateExamination(Long id, ExaminationDto dto) {
        return updateExamination(id, dto, null);
    }

    @Transactional
    public ExaminationDto updateExamination(Long id, ExaminationDto dto, Authentication authentication) {
        validateId(id);
        Examination existing = examinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "update examinations");

        validateExamDetails(dto.getStartTime(), dto.getEndTime(), dto.getMaximumMarks(), dto.getPassingMarks());

        Subject subjectEntity = resolveOptionalSubject(dto.getSubjectId());
        String examName = normalizeRequired(dto.getExamName());
        String subject = subjectEntity != null ? subjectEntity.getSubjectName() : normalizeRequired(dto.getSubject());
        String department = subjectEntity != null ? subjectEntity.getDepartment() : normalizeRequired(dto.getDepartment());
        Integer semester = subjectEntity != null && dto.getSemester() == null ? subjectEntity.getSemester() : dto.getSemester();
        AdminScopeHelper.requireDepartmentAccess(department, authentication, userRepository, "move examinations");

        if (examinationRepository.existsByExamNameIgnoreCaseAndSubjectIgnoreCaseAndDepartmentIgnoreCaseAndSemesterAndExamDateAndIdNot(
                examName, subject, department, semester, dto.getExamDate(), id)) {
            throw new ConflictException("An examination with the same name, subject, department, semester, and date already exists");
        }

        applyFields(existing, examName, subject, subjectEntity, department, semester, dto);
        return toDto(examinationRepository.save(existing));
    }

    @Transactional
    public void deleteExamination(Long id) {
        deleteExamination(id, null);
    }

    @Transactional
    public void deleteExamination(Long id, Authentication authentication) {
        validateId(id);
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        if (restrictedDept.isPresent()) {
            Examination existing = examinationRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + id));
            AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "delete examinations");
        } else if (!examinationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Examination not found with id: " + id);
        }
        if (examResultRepository.existsByExaminationId(id)) {
            throw new ConflictException("Cannot delete examination that already has recorded student marks");
        }
        examinationRepository.deleteById(id);
    }

    private void validateExamDetails(
            LocalTime startTime,
            LocalTime endTime,
            Integer maximumMarks,
            Integer passingMarks) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new BadRequestException("Examination end time must be after start time");
        }
        if (maximumMarks == null || maximumMarks <= 0) {
            throw new BadRequestException("Maximum marks must be greater than zero");
        }
        if (passingMarks == null || passingMarks < 0 || passingMarks > maximumMarks) {
            throw new BadRequestException("Passing marks must be between 0 and maximum marks");
        }
    }

    private boolean matchesAssignedSubject(Examination exam, List<FacultySubjectAssignment> assignments) {
        return assignments.stream().anyMatch(a -> {
            if (exam.getSubjectEntity() != null && exam.getSubjectEntity().getId().equals(a.getSubject().getId())) {
                return true;
            }
            return exam.getSubject().trim().equalsIgnoreCase(a.getSubject().getSubjectName().trim())
                    && exam.getDepartment().trim().equalsIgnoreCase(a.getSubject().getDepartment().trim());
        });
    }

    private Subject resolveOptionalSubject(Long subjectId) {
        if (subjectId == null) {
            return null;
        }
        validateId(subjectId);
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + subjectId));
    }

    private boolean isPermittedForFaculty(Examination exam, Faculty faculty, Set<String> taughtSubjects) {
        return exam.getDepartment().equalsIgnoreCase(faculty.getDepartment())
                || taughtSubjects.contains(exam.getSubject().trim().toLowerCase());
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

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Examination id must be a positive number");
        }
    }

    private void applyFields(
            Examination target,
            String examName,
            String subject,
            Subject subjectEntity,
            String department,
            Integer semester,
            ExaminationDto dto) {
        target.setExamName(examName);
        target.setSubject(subject);
        target.setSubjectEntity(subjectEntity);
        target.setDepartment(department);
        target.setSemester(semester);
        target.setExamDate(dto.getExamDate());
        target.setStartTime(dto.getStartTime());
        target.setEndTime(dto.getEndTime());
        target.setMaximumMarks(dto.getMaximumMarks());
        target.setPassingMarks(dto.getPassingMarks());
    }

    private ExaminationDto toDto(Examination exam) {
        ExaminationDto dto = new ExaminationDto();
        dto.setId(exam.getId());
        dto.setExamName(exam.getExamName());
        dto.setSubject(exam.getSubject());
        dto.setSubjectId(exam.getSubjectEntity() != null ? exam.getSubjectEntity().getId() : null);
        dto.setDepartment(exam.getDepartment());
        dto.setSemester(exam.getSemester());
        dto.setExamDate(exam.getExamDate());
        dto.setStartTime(exam.getStartTime());
        dto.setEndTime(exam.getEndTime());
        dto.setMaximumMarks(exam.getMaximumMarks());
        dto.setPassingMarks(exam.getPassingMarks());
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
