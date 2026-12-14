package com.smartcampus.service;

import com.smartcampus.dto.ExamResultDto;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.ResultStatus;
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
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import com.smartcampus.security.AdminScopeHelper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ExamResultService {

    private final ExamResultRepository examResultRepository;
    private final ExaminationRepository examinationRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final UserRepository userRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final StudentSubjectEnrollmentRepository enrollmentRepository;

    public ExamResultService(
            ExamResultRepository examResultRepository,
            ExaminationRepository examinationRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            TimetableEntryRepository timetableEntryRepository,
            UserRepository userRepository,
            FacultySubjectAssignmentRepository assignmentRepository,
            StudentSubjectEnrollmentRepository enrollmentRepository) {
        this.examResultRepository = examResultRepository;
        this.examinationRepository = examinationRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    public List<ExamResultDto> getResults(
            Authentication authentication,
            Long examIdFilter,
            Long studentIdFilter) {

        List<ExamResult> results;
        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (studentIdFilter != null && !studentIdFilter.equals(ownStudent.getId())) {
                throw new AccessDeniedException("Students can view only their own examination results");
            }
            results = examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(ownStudent.getId());
        } else if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());

            if (examIdFilter != null) {
                Examination exam = findExamination(examIdFilter);
                ensureFacultyExamPermission(exam, ownFaculty, assignments);
                results = examResultRepository.findByExaminationIdOrderByStudentRollNumberAsc(examIdFilter).stream()
                        .filter(r -> isStudentEnrolledInExam(r.getExamination(), r.getStudent(), assignments))
                        .toList();
            } else {
                results = examResultRepository.findAllByOrderByExaminationExamDateDescIdDesc().stream()
                        .filter(r -> isFacultyExamPermitted(r.getExamination(), ownFaculty, assignments)
                                && isStudentEnrolledInExam(r.getExamination(), r.getStudent(), assignments))
                        .toList();
            }
        } else {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            if (examIdFilter != null) {
                validateId(examIdFilter, "Examination id");
                if (restrictedDept.isPresent()) {
                    Examination exam = findExamination(examIdFilter);
                    AdminScopeHelper.requireDepartmentAccess(exam.getDepartment(), authentication, userRepository, "view exam results");
                }
                results = examResultRepository.findByExaminationIdOrderByStudentRollNumberAsc(examIdFilter);
            } else if (studentIdFilter != null) {
                validateId(studentIdFilter, "Student id");
                if (restrictedDept.isPresent()) {
                    Student student = findStudent(studentIdFilter);
                    AdminScopeHelper.requireDepartmentAccess(student.getDepartment(), authentication, userRepository, "view exam results");
                }
                results = examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(studentIdFilter);
            } else {
                results = examResultRepository.findAllByOrderByExaminationExamDateDescIdDesc().stream()
                        .filter(r -> AdminScopeHelper.matchesDepartment(r.getExamination().getDepartment(), restrictedDept))
                        .toList();
            }
        }

        return results.stream()
                .filter(r -> examIdFilter == null || examIdFilter.equals(r.getExamination().getId()))
                .filter(r -> studentIdFilter == null || studentIdFilter.equals(r.getStudent().getId()))
                .map(this::toDto)
                .toList();
    }

    public ExamResultDto getResultById(Long id, Authentication authentication) {
        validateId(id, "Result id");
        ExamResult result = examResultRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination result not found with id: " + id));

        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (!result.getStudent().getId().equals(ownStudent.getId())) {
                throw new AccessDeniedException("Students can view only their own examination results");
            }
        } else if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            ensureFacultyExamPermission(
                    result.getExamination(),
                    ownFaculty,
                    assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId()));
        } else {
            AdminScopeHelper.requireDepartmentAccess(result.getExamination().getDepartment(), authentication, userRepository, "view exam results");
        }

        return toDto(result);
    }

    @Transactional
    public ExamResultDto enterMarks(ExamResultDto dto, Authentication authentication) {
        Examination exam = findExamination(dto.getExamId());
        Student student = findStudent(dto.getStudentId());

        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            ensureFacultyExamPermission(exam, ownFaculty, assignments);
            ensureStudentEnrolledForFaculty(exam, student, assignments);
        } else {
            AdminScopeHelper.requireDepartmentAccess(exam.getDepartment(), authentication, userRepository, "enter exam marks");
        }

        double resolvedMarks = resolveAndValidateMarks(dto, exam);

        if (examResultRepository.existsByExaminationIdAndStudentId(exam.getId(), student.getId())) {
            throw new ConflictException("Marks have already been entered for this student and examination");
        }

        ExamResult entity = new ExamResult();
        applyCalculation(entity, exam, student, dto, resolvedMarks, authentication);
        return toDto(examResultRepository.save(entity));
    }

    @Transactional
    public ExamResultDto updateMarks(Long id, ExamResultDto dto, Authentication authentication) {
        validateId(id, "Result id");
        ExamResult existing = examResultRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination result not found with id: " + id));

        Examination exam = findExamination(dto.getExamId());
        Student student = findStudent(dto.getStudentId());

        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            ensureFacultyExamPermission(existing.getExamination(), ownFaculty, assignments);
            ensureFacultyExamPermission(exam, ownFaculty, assignments);
            ensureStudentEnrolledForFaculty(exam, student, assignments);
        } else {
            AdminScopeHelper.requireDepartmentAccess(existing.getExamination().getDepartment(), authentication, userRepository, "update exam marks");
            AdminScopeHelper.requireDepartmentAccess(exam.getDepartment(), authentication, userRepository, "update exam marks");
        }

        double resolvedMarks = resolveAndValidateMarks(dto, exam);

        if (examResultRepository.existsByExaminationIdAndStudentIdAndIdNot(exam.getId(), student.getId(), id)) {
            throw new ConflictException("Marks have already been entered for this student and examination");
        }

        applyCalculation(existing, exam, student, dto, resolvedMarks, authentication);
        return toDto(examResultRepository.save(existing));
    }

    @Transactional
    public void deleteResult(Long id) {
        deleteResult(id, null);
    }

    @Transactional
    public void deleteResult(Long id, Authentication authentication) {
        validateId(id, "Result id");
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        if (restrictedDept.isPresent()) {
            ExamResult existing = examResultRepository.findWithDetailsById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Examination result not found with id: " + id));
            AdminScopeHelper.requireDepartmentAccess(existing.getExamination().getDepartment(), authentication, userRepository, "delete exam results");
        } else if (!examResultRepository.existsById(id)) {
            throw new ResourceNotFoundException("Examination result not found with id: " + id);
        }
        examResultRepository.deleteById(id);
    }

    private double resolveAndValidateMarks(ExamResultDto dto, Examination exam) {
        Double internal = dto.getInternalMarks();
        Double external = dto.getExternalMarks();

        if (internal != null || external != null) {
            if (internal == null || external == null) {
                throw new BadRequestException("Please enter both internal marks and external marks");
            }
            if (internal < 0.0 || external < 0.0) {
                throw new BadRequestException("Internal and external marks cannot be negative");
            }
            Subject subject = exam.getSubjectEntity();
            if (subject != null) {
                if (internal > subject.getMaxInternalMarks()) {
                    throw new BadRequestException(
                            "Internal marks cannot exceed subject maximum (" + subject.getMaxInternalMarks() + ")");
                }
                if (external > subject.getMaxExternalMarks()) {
                    throw new BadRequestException(
                            "External marks cannot exceed subject maximum (" + subject.getMaxExternalMarks() + ")");
                }
            }
            double sum = Math.round((internal + external) * 100.0) / 100.0;
            if (dto.getMarksObtained() != null && Math.abs(dto.getMarksObtained() - sum) > 0.01) {
                throw new BadRequestException("Total marks obtained must equal internal marks plus external marks");
            }
            validateMarks(sum, exam);
            return sum;
        }

        validateMarks(dto.getMarksObtained(), exam);
        return Math.round(dto.getMarksObtained() * 100.0) / 100.0;
    }

    private void validateMarks(Double marksObtained, Examination exam) {
        if (marksObtained == null || marksObtained < 0.0 || marksObtained > exam.getMaximumMarks()) {
            throw new BadRequestException(
                    "Marks obtained must be between 0 and " + exam.getMaximumMarks());
        }
    }

    private void applyCalculation(
            ExamResult target,
            Examination exam,
            Student student,
            ExamResultDto dto,
            double roundedMarks,
            Authentication authentication) {
        double percentage = Math.round(((roundedMarks * 100.0) / exam.getMaximumMarks()) * 100.0) / 100.0;
        ResultStatus status = roundedMarks >= exam.getPassingMarks() ? ResultStatus.PASS : ResultStatus.FAIL;

        target.setExamination(exam);
        target.setStudent(student);
        target.setMarksObtained(roundedMarks);
        target.setInternalMarks(dto.getInternalMarks() != null ? Math.round(dto.getInternalMarks() * 100.0) / 100.0 : null);
        target.setExternalMarks(dto.getExternalMarks() != null ? Math.round(dto.getExternalMarks() * 100.0) / 100.0 : null);
        target.setPercentage(percentage);
        target.setResultStatus(status);
        target.setEnteredBy(authentication != null ? authentication.getName() : null);
    }

    private void ensureFacultyExamPermission(
            Examination exam,
            Faculty faculty,
            List<FacultySubjectAssignment> assignments) {
        if (!isFacultyExamPermitted(exam, faculty, assignments)) {
            throw new AccessDeniedException(
                    "Faculty can enter or view marks only for examinations in their assigned subjects");
        }
    }

    private boolean isFacultyExamPermitted(
            Examination exam,
            Faculty faculty,
            List<FacultySubjectAssignment> assignments) {
        if (assignments == null || assignments.isEmpty()) {
            return false;
        }
        return assignments.stream().anyMatch(a -> {
            if (exam.getSubjectEntity() != null && exam.getSubjectEntity().getId().equals(a.getSubject().getId())) {
                return true;
            }
            return exam.getSubject().trim().equalsIgnoreCase(a.getSubject().getSubjectName().trim())
                    && exam.getDepartment().trim().equalsIgnoreCase(a.getSubject().getDepartment().trim());
        });
    }

    private void ensureStudentEnrolledForFaculty(
            Examination exam,
            Student student,
            List<FacultySubjectAssignment> assignments) {
        if (!isStudentEnrolledInExam(exam, student, assignments)) {
            throw new BadRequestException("Selected student is not enrolled in this subject");
        }
    }

    private boolean isStudentEnrolledInExam(
            Examination exam,
            Student student,
            List<FacultySubjectAssignment> assignments) {
        if (exam.getSubjectEntity() != null) {
            return enrollmentRepository.existsByStudentIdAndSubjectId(student.getId(), exam.getSubjectEntity().getId());
        }
        return assignments.stream()
                .filter(a -> exam.getSubject().trim().equalsIgnoreCase(a.getSubject().getSubjectName().trim())
                        && exam.getDepartment().trim().equalsIgnoreCase(a.getSubject().getDepartment().trim()))
                .anyMatch(a -> enrollmentRepository.existsByStudentIdAndSubjectId(student.getId(), a.getSubject().getId()));
    }

    private boolean isPermittedForFaculty(Examination exam, Faculty faculty, Set<String> taughtSubjects) {
        return exam.getDepartment().equalsIgnoreCase(faculty.getDepartment())
                || taughtSubjects.contains(exam.getSubject().trim().toLowerCase());
    }

    private Set<String> resolveFacultySubjects(Long facultyId) {
        return timetableEntryRepository
                .findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(facultyId)
                .stream()
                .map(TimetableEntry::getSubject)
                .map(s -> s.trim().toLowerCase())
                .collect(Collectors.toSet());
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private Examination findExamination(Long examId) {
        validateId(examId, "Examination id");
        return examinationRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + examId));
    }

    private Student findStudent(Long studentId) {
        validateId(studentId, "Student id");
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));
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

    private ExamResultDto toDto(ExamResult result) {
        ExamResultDto dto = new ExamResultDto();
        dto.setId(result.getId());
        dto.setExamId(result.getExamination().getId());
        dto.setExamName(result.getExamination().getExamName());
        dto.setSubject(result.getExamination().getSubject());
        dto.setDepartment(result.getExamination().getDepartment());
        dto.setSemester(result.getExamination().getSemester());
        dto.setExamDate(result.getExamination().getExamDate());
        dto.setMaximumMarks(result.getExamination().getMaximumMarks());
        dto.setPassingMarks(result.getExamination().getPassingMarks());
        dto.setStudentId(result.getStudent().getId());
        dto.setStudentName(result.getStudent().getName());
        dto.setStudentRollNumber(result.getStudent().getRollNumber());
        dto.setMarksObtained(result.getMarksObtained());
        dto.setInternalMarks(result.getInternalMarks());
        dto.setExternalMarks(result.getExternalMarks());
        dto.setPercentage(result.getPercentage());
        dto.setResultStatus(result.getResultStatus());
        dto.setEnteredBy(result.getEnteredBy());
        dto.setUpdatedAt(result.getUpdatedAt());
        return dto;
    }
}
