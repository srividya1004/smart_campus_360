package com.smartcampus.service;

import com.smartcampus.dto.ExaminationDto;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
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

import java.time.LocalTime;
import java.util.List;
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

    public ExaminationService(
            ExaminationRepository examinationRepository,
            ExamResultRepository examResultRepository,
            TimetableEntryRepository timetableEntryRepository,
            FacultyRepository facultyRepository,
            StudentRepository studentRepository,
            UserRepository userRepository) {
        this.examinationRepository = examinationRepository;
        this.examResultRepository = examResultRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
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
            Set<String> taughtSubjects = timetableEntryRepository
                    .findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(ownFaculty.getId())
                    .stream()
                    .map(TimetableEntry::getSubject)
                    .map(s -> s.trim().toLowerCase())
                    .collect(Collectors.toSet());

            exams = examinationRepository.findAllByOrderByExamDateAscStartTimeAsc().stream()
                    .filter(exam -> isPermittedForFaculty(exam, ownFaculty, taughtSubjects))
                    .toList();
        } else {
            exams = examinationRepository.findAllByOrderByExamDateAscStartTimeAsc();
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
            Set<String> taughtSubjects = timetableEntryRepository
                    .findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(ownFaculty.getId())
                    .stream()
                    .map(TimetableEntry::getSubject)
                    .map(s -> s.trim().toLowerCase())
                    .collect(Collectors.toSet());
            if (!isPermittedForFaculty(exam, ownFaculty, taughtSubjects)) {
                throw new AccessDeniedException("Faculty can view only examinations relevant to their department or subjects");
            }
        }

        return toDto(exam);
    }

    @Transactional
    public ExaminationDto createExamination(ExaminationDto dto) {
        validateExamDetails(dto.getStartTime(), dto.getEndTime(), dto.getMaximumMarks(), dto.getPassingMarks());

        String examName = normalizeRequired(dto.getExamName());
        String subject = normalizeRequired(dto.getSubject());
        String department = normalizeRequired(dto.getDepartment());

        if (examinationRepository.existsByExamNameIgnoreCaseAndSubjectIgnoreCaseAndDepartmentIgnoreCaseAndSemesterAndExamDate(
                examName, subject, department, dto.getSemester(), dto.getExamDate())) {
            throw new ConflictException("An examination with the same name, subject, department, semester, and date already exists");
        }

        Examination entity = new Examination();
        applyFields(entity, examName, subject, department, dto);
        return toDto(examinationRepository.save(entity));
    }

    @Transactional
    public ExaminationDto updateExamination(Long id, ExaminationDto dto) {
        validateId(id);
        Examination existing = examinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + id));

        validateExamDetails(dto.getStartTime(), dto.getEndTime(), dto.getMaximumMarks(), dto.getPassingMarks());

        String examName = normalizeRequired(dto.getExamName());
        String subject = normalizeRequired(dto.getSubject());
        String department = normalizeRequired(dto.getDepartment());

        if (examinationRepository.existsByExamNameIgnoreCaseAndSubjectIgnoreCaseAndDepartmentIgnoreCaseAndSemesterAndExamDateAndIdNot(
                examName, subject, department, dto.getSemester(), dto.getExamDate(), id)) {
            throw new ConflictException("An examination with the same name, subject, department, semester, and date already exists");
        }

        applyFields(existing, examName, subject, department, dto);
        return toDto(examinationRepository.save(existing));
    }

    @Transactional
    public void deleteExamination(Long id) {
        validateId(id);
        if (!examinationRepository.existsById(id)) {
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
            String department,
            ExaminationDto dto) {
        target.setExamName(examName);
        target.setSubject(subject);
        target.setDepartment(department);
        target.setSemester(dto.getSemester());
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
