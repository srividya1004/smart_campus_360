package com.smartcampus.service;

import com.smartcampus.dto.ExamResultDto;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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

    public ExamResultService(
            ExamResultRepository examResultRepository,
            ExaminationRepository examinationRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            TimetableEntryRepository timetableEntryRepository,
            UserRepository userRepository) {
        this.examResultRepository = examResultRepository;
        this.examinationRepository = examinationRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.userRepository = userRepository;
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
            Set<String> taughtSubjects = resolveFacultySubjects(ownFaculty.getId());

            if (examIdFilter != null) {
                Examination exam = findExamination(examIdFilter);
                ensureFacultyPermitted(exam, ownFaculty, taughtSubjects);
                results = examResultRepository.findByExaminationIdOrderByStudentRollNumberAsc(examIdFilter);
            } else {
                results = examResultRepository.findAllByOrderByExaminationExamDateDescIdDesc().stream()
                        .filter(r -> isPermittedForFaculty(r.getExamination(), ownFaculty, taughtSubjects))
                        .toList();
            }
        } else {
            if (examIdFilter != null) {
                validateId(examIdFilter, "Examination id");
                results = examResultRepository.findByExaminationIdOrderByStudentRollNumberAsc(examIdFilter);
            } else if (studentIdFilter != null) {
                validateId(studentIdFilter, "Student id");
                results = examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(studentIdFilter);
            } else {
                results = examResultRepository.findAllByOrderByExaminationExamDateDescIdDesc();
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
            ensureFacultyPermitted(result.getExamination(), ownFaculty, resolveFacultySubjects(ownFaculty.getId()));
        }

        return toDto(result);
    }

    @Transactional
    public ExamResultDto enterMarks(ExamResultDto dto, Authentication authentication) {
        Examination exam = findExamination(dto.getExamId());
        Student student = findStudent(dto.getStudentId());

        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            ensureFacultyPermitted(exam, ownFaculty, resolveFacultySubjects(ownFaculty.getId()));
        }

        validateMarks(dto.getMarksObtained(), exam);

        if (examResultRepository.existsByExaminationIdAndStudentId(exam.getId(), student.getId())) {
            throw new ConflictException("Marks have already been entered for this student and examination");
        }

        ExamResult entity = new ExamResult();
        applyCalculation(entity, exam, student, dto.getMarksObtained(), authentication);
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
            Set<String> taughtSubjects = resolveFacultySubjects(ownFaculty.getId());
            ensureFacultyPermitted(existing.getExamination(), ownFaculty, taughtSubjects);
            ensureFacultyPermitted(exam, ownFaculty, taughtSubjects);
        }

        validateMarks(dto.getMarksObtained(), exam);

        if (examResultRepository.existsByExaminationIdAndStudentIdAndIdNot(exam.getId(), student.getId(), id)) {
            throw new ConflictException("Marks have already been entered for this student and examination");
        }

        applyCalculation(existing, exam, student, dto.getMarksObtained(), authentication);
        return toDto(examResultRepository.save(existing));
    }

    @Transactional
    public void deleteResult(Long id) {
        validateId(id, "Result id");
        if (!examResultRepository.existsById(id)) {
            throw new ResourceNotFoundException("Examination result not found with id: " + id);
        }
        examResultRepository.deleteById(id);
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
            Double marksObtained,
            Authentication authentication) {
        double roundedMarks = Math.round(marksObtained * 100.0) / 100.0;
        double percentage = Math.round(((roundedMarks * 100.0) / exam.getMaximumMarks()) * 100.0) / 100.0;
        ResultStatus status = roundedMarks >= exam.getPassingMarks() ? ResultStatus.PASS : ResultStatus.FAIL;

        target.setExamination(exam);
        target.setStudent(student);
        target.setMarksObtained(roundedMarks);
        target.setPercentage(percentage);
        target.setResultStatus(status);
        target.setEnteredBy(authentication != null ? authentication.getName() : null);
    }

    private void ensureFacultyPermitted(Examination exam, Faculty faculty, Set<String> taughtSubjects) {
        if (!isPermittedForFaculty(exam, faculty, taughtSubjects)) {
            throw new AccessDeniedException(
                    "Faculty can enter or view marks only for examinations in their department or assigned subjects");
        }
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
        dto.setPercentage(result.getPercentage());
        dto.setResultStatus(result.getResultStatus());
        dto.setEnteredBy(result.getEnteredBy());
        dto.setUpdatedAt(result.getUpdatedAt());
        return dto;
    }
}
