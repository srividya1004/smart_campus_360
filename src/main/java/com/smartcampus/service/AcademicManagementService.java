package com.smartcampus.service;

import com.smartcampus.dto.AcademicDepartmentDto;
import com.smartcampus.dto.AcademicSectionDto;
import com.smartcampus.dto.ExamResultDto;
import com.smartcampus.dto.FacultySubjectAssignmentDto;
import com.smartcampus.dto.StudentAcademicDashboardDto;
import com.smartcampus.dto.StudentAcademicDashboardDto.SubjectAttendanceBreakdownDto;
import com.smartcampus.dto.StudentSubjectEnrollmentDto;
import com.smartcampus.dto.SubjectDto;
import com.smartcampus.dto.TimetableEntryDto;
import com.smartcampus.entity.AcademicDepartment;
import com.smartcampus.entity.AcademicSection;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentSubjectEnrollment;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AcademicDepartmentRepository;
import com.smartcampus.repository.AcademicSectionRepository;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
import com.smartcampus.repository.SubjectRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import com.smartcampus.security.AdminScopeHelper;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AcademicManagementService {

    private final AcademicDepartmentRepository departmentRepository;
    private final AcademicSectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final StudentSubjectEnrollmentRepository enrollmentRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExamResultRepository examResultRepository;
    private final ExaminationRepository examinationRepository;
    private final TimetableEntryRepository timetableEntryRepository;

    public AcademicManagementService(
            AcademicDepartmentRepository departmentRepository,
            AcademicSectionRepository sectionRepository,
            SubjectRepository subjectRepository,
            FacultySubjectAssignmentRepository assignmentRepository,
            StudentSubjectEnrollmentRepository enrollmentRepository,
            FacultyRepository facultyRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            AttendanceRepository attendanceRepository,
            ExamResultRepository examResultRepository,
            ExaminationRepository examinationRepository,
            TimetableEntryRepository timetableEntryRepository) {
        this.departmentRepository = departmentRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.assignmentRepository = assignmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.attendanceRepository = attendanceRepository;
        this.examResultRepository = examResultRepository;
        this.examinationRepository = examinationRepository;
        this.timetableEntryRepository = timetableEntryRepository;
    }

    // ---- Departments ----

    public List<AcademicDepartmentDto> getDepartments(Authentication authentication) {
        return getDepartments(authentication, false);
    }

    public List<AcademicDepartmentDto> getDepartments(Authentication authentication, boolean activeOnly) {
        if (hasRole(authentication, "ROLE_ADMIN")) {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            List<AcademicDepartment> source = activeOnly
                    ? departmentRepository.findByActiveTrueOrderByNameAsc()
                    : departmentRepository.findAllByOrderByNameAsc();
            return source.stream()
                    .filter(dept -> AdminScopeHelper.matchesDepartment(dept.getName(), restrictedDept))
                    .map(this::toDepartmentDto)
                    .toList();
        }
        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            Set<String> assignedDepts = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId()).stream()
                    .map(a -> a.getSubject().getDepartment().trim().toLowerCase())
                    .collect(Collectors.toSet());
            if (assignedDepts.isEmpty()) {
                return List.of();
            }
            return departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                    .filter(dept -> assignedDepts.contains(dept.getName().trim().toLowerCase()))
                    .map(this::toDepartmentDto)
                    .toList();
        }
        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            String ownDept = normalizeOptional(ownStudent.getDepartment());
            if (ownDept == null) {
                return List.of();
            }
            return departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                    .filter(dept -> dept.getName().equalsIgnoreCase(ownDept))
                    .map(this::toDepartmentDto)
                    .toList();
        }
        return departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(this::toDepartmentDto)
                .toList();
    }

    @Transactional
    public AcademicDepartmentDto createDepartment(AcademicDepartmentDto dto, Authentication authentication) {
        requireGlobalAdmin(authentication, "create academic departments");
        String code = normalizeRequired(dto.getCode()).toUpperCase();
        String name = normalizeRequired(dto.getName());

        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Department code already exists");
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department name already exists");
        }

        AcademicDepartment dept = new AcademicDepartment();
        dept.setCode(code);
        dept.setName(name);
        dept.setActive(dto.isActive());
        return toDepartmentDto(departmentRepository.save(dept));
    }

    @Transactional
    public AcademicDepartmentDto updateDepartment(Long id, AcademicDepartmentDto dto, Authentication authentication) {
        requireGlobalAdmin(authentication, "update academic departments");
        validateId(id, "Department id");
        AcademicDepartment existing = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic department not found with id: " + id));

        String code = normalizeRequired(dto.getCode()).toUpperCase();
        String name = normalizeRequired(dto.getName());

        if (departmentRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("Department code already exists");
        }
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Department name already exists");
        }

        String oldName = existing.getName();
        existing.setCode(code);
        existing.setName(name);
        existing.setActive(dto.isActive());
        AcademicDepartment saved = departmentRepository.save(existing);
        if (!oldName.equalsIgnoreCase(name)) {
            synchronizeDepartmentRename(oldName, name);
        }
        return toDepartmentDto(saved);
    }

    @Transactional
    public void deleteDepartment(Long id, Authentication authentication) {
        requireGlobalAdmin(authentication, "delete academic departments");
        validateId(id, "Department id");
        AcademicDepartment existing = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic department not found with id: " + id));

        if (!subjectRepository.findByDepartmentIgnoreCaseOrderBySemesterAscSubjectNameAsc(existing.getName()).isEmpty()) {
            throw new ConflictException("Cannot delete department that has registered subjects");
        }
        if (!sectionRepository.findByDepartmentIgnoreCaseOrderBySemesterAscSectionNameAsc(existing.getName()).isEmpty()) {
            throw new ConflictException("Cannot delete department that has registered sections");
        }
        if (studentRepository.findAll().stream().anyMatch(s -> existing.getName().equalsIgnoreCase(s.getDepartment()))) {
            throw new ConflictException("Cannot delete department that has enrolled students");
        }
        if (facultyRepository.findAll().stream().anyMatch(f -> existing.getName().equalsIgnoreCase(f.getDepartment()))) {
            throw new ConflictException("Cannot delete department that has assigned faculty");
        }
        departmentRepository.deleteById(id);
    }

    private void synchronizeDepartmentRename(String oldName, String newName) {
        sectionRepository.findByDepartmentIgnoreCaseOrderBySemesterAscSectionNameAsc(oldName)
                .forEach(s -> {
                    s.setDepartment(newName);
                    sectionRepository.save(s);
                });
        subjectRepository.findByDepartmentIgnoreCaseOrderBySemesterAscSubjectNameAsc(oldName)
                .forEach(sub -> {
                    sub.setDepartment(newName);
                    subjectRepository.save(sub);
                });
        studentRepository.findAll().stream()
                .filter(st -> oldName.equalsIgnoreCase(st.getDepartment()))
                .forEach(st -> {
                    st.setDepartment(newName);
                    studentRepository.save(st);
                });
        facultyRepository.findAll().stream()
                .filter(f -> oldName.equalsIgnoreCase(f.getDepartment()))
                .forEach(f -> {
                    f.setDepartment(newName);
                    facultyRepository.save(f);
                });
        userRepository.findAll().stream()
                .filter(u -> u.getDepartment() != null && oldName.equalsIgnoreCase(u.getDepartment()))
                .forEach(u -> {
                    u.setDepartment(newName);
                    userRepository.save(u);
                });
        timetableEntryRepository.findAll().stream()
                .filter(t -> oldName.equalsIgnoreCase(t.getDepartment()))
                .forEach(t -> {
                    t.setDepartment(newName);
                    timetableEntryRepository.save(t);
                });
        examinationRepository.findAllByOrderByExamDateAscStartTimeAsc().stream()
                .filter(e -> oldName.equalsIgnoreCase(e.getDepartment()))
                .forEach(e -> {
                    e.setDepartment(newName);
                    examinationRepository.save(e);
                });
    }

    // ---- Semesters & Sections ----

    public List<AcademicSectionDto> getSections(
            Authentication authentication,
            String departmentFilter,
            Integer semesterFilter) {
        return getSections(authentication, null, departmentFilter, semesterFilter);
    }

    public List<AcademicSectionDto> getSections(
            Authentication authentication,
            Long departmentIdFilter,
            String departmentFilter,
            Integer semesterFilter) {

        String normalizedDeptFilter = resolveDepartmentFilterName(
                departmentIdFilter, departmentFilter, authentication, "view academic sections");
        List<AcademicSection> sections;

        if (hasRole(authentication, "ROLE_ADMIN")) {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            sections = sectionRepository.findAllByOrderByDepartmentAscSemesterAscSectionNameAsc().stream()
                    .filter(s -> AdminScopeHelper.matchesDepartment(s.getDepartment(), restrictedDept))
                    .toList();
        } else if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            Set<String> allowedDepartments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId()).stream()
                    .map(a -> a.getSubject().getDepartment().trim().toLowerCase())
                    .collect(Collectors.toSet());
            allowedDepartments.add(ownFaculty.getDepartment().trim().toLowerCase());
            sections = sectionRepository.findAllByOrderByDepartmentAscSemesterAscSectionNameAsc().stream()
                    .filter(AcademicSection::isActive)
                    .filter(s -> allowedDepartments.contains(s.getDepartment().trim().toLowerCase()))
                    .toList();
        } else {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            sections = sectionRepository.findByDepartmentIgnoreCaseOrderBySemesterAscSectionNameAsc(ownStudent.getDepartment()).stream()
                    .filter(AcademicSection::isActive)
                    .toList();
        }

        Map<String, Long> deptIdMap = buildDepartmentIdMap();
        return sections.stream()
                .filter(s -> normalizedDeptFilter == null || s.getDepartment().equalsIgnoreCase(normalizedDeptFilter))
                .filter(s -> semesterFilter == null || semesterFilter.equals(s.getSemester()))
                .map(s -> toSectionDto(s, deptIdMap))
                .toList();
    }

    @Transactional
    public AcademicSectionDto createSection(AcademicSectionDto dto, Authentication authentication) {
        requireAdmin(authentication, "create academic sections");
        String department = resolveWriteDepartmentName(dto.getDepartmentId(), dto.getDepartment(), authentication, "create sections");
        String sectionName = normalizeRequired(dto.getSectionName()).toUpperCase();

        if (sectionRepository.existsByDepartmentIgnoreCaseAndSemesterAndSectionNameIgnoreCase(
                department, dto.getSemester(), sectionName)) {
            throw new ConflictException("Section already exists for this department and semester");
        }

        AcademicSection entity = new AcademicSection();
        entity.setDepartment(department);
        entity.setSemester(dto.getSemester());
        entity.setSectionName(sectionName);
        entity.setActive(dto.isActive());
        return toSectionDto(sectionRepository.save(entity), buildDepartmentIdMap());
    }

    @Transactional
    public AcademicSectionDto updateSection(Long id, AcademicSectionDto dto, Authentication authentication) {
        requireAdmin(authentication, "update academic sections");
        validateId(id, "Section id");
        AcademicSection existing = sectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic section not found with id: " + id));

        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "update sections");
        String department = resolveWriteDepartmentName(dto.getDepartmentId(), dto.getDepartment(), authentication, "move sections");
        String sectionName = normalizeRequired(dto.getSectionName()).toUpperCase();

        if (sectionRepository.existsByDepartmentIgnoreCaseAndSemesterAndSectionNameIgnoreCaseAndIdNot(
                department, dto.getSemester(), sectionName, id)) {
            throw new ConflictException("Section already exists for this department and semester");
        }

        existing.setDepartment(department);
        existing.setSemester(dto.getSemester());
        existing.setSectionName(sectionName);
        existing.setActive(dto.isActive());
        return toSectionDto(sectionRepository.save(existing), buildDepartmentIdMap());
    }

    @Transactional
    public void deleteSection(Long id, Authentication authentication) {
        requireAdmin(authentication, "delete academic sections");
        validateId(id, "Section id");
        AcademicSection existing = sectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic section not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "delete sections");
        sectionRepository.deleteById(id);
    }

    // ---- Subjects ----

    public List<SubjectDto> getSubjects(
            Authentication authentication,
            String departmentFilter,
            Integer semesterFilter) {
        return getSubjects(authentication, null, departmentFilter, semesterFilter);
    }

    public List<SubjectDto> getSubjects(
            Authentication authentication,
            Long departmentIdFilter,
            String departmentFilter,
            Integer semesterFilter) {

        String normalizedDept = resolveDepartmentFilterName(
                departmentIdFilter, departmentFilter, authentication, "view subjects");
        List<Subject> subjects;

        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            subjects = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId()).stream()
                    .map(FacultySubjectAssignment::getSubject)
                    .collect(Collectors.toMap(Subject::getId, s -> s, (a, b) -> a, LinkedHashMap::new))
                    .values()
                    .stream()
                    .toList();
        } else if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            subjects = enrollmentRepository.findByStudentIdOrderByIdAsc(ownStudent.getId()).stream()
                    .map(StudentSubjectEnrollment::getSubject)
                    .toList();
        } else {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            subjects = subjectRepository.findAll(Sort.by(Sort.Direction.ASC, "department", "semester", "subjectName")).stream()
                    .filter(subject -> AdminScopeHelper.matchesDepartment(subject.getDepartment(), restrictedDept))
                    .toList();
        }

        Map<String, Long> deptIdMap = buildDepartmentIdMap();
        return subjects.stream()
                .filter(s -> normalizedDept == null || s.getDepartment().equalsIgnoreCase(normalizedDept))
                .filter(s -> semesterFilter == null || semesterFilter.equals(s.getSemester()))
                .map(s -> toSubjectDto(s, deptIdMap))
                .toList();
    }

    @Transactional
    public SubjectDto createSubject(SubjectDto dto, Authentication authentication) {
        requireAdmin(authentication, "create subjects");
        String code = normalizeRequired(dto.getSubjectCode()).toUpperCase();
        String name = normalizeRequired(dto.getSubjectName());
        String department = resolveWriteDepartmentName(dto.getDepartmentId(), dto.getDepartment(), authentication, "create subjects");
        validateSubjectMarks(dto.getMaxInternalMarks(), dto.getMaxExternalMarks());

        if (subjectRepository.existsBySubjectCodeIgnoreCase(code)) {
            throw new ConflictException("Subject code already exists");
        }

        Subject subject = new Subject();
        subject.setSubjectCode(code);
        subject.setSubjectName(name);
        subject.setDepartment(department);
        subject.setSemester(dto.getSemester());
        subject.setCredits(dto.getCredits());
        subject.setMaxInternalMarks(dto.getMaxInternalMarks());
        subject.setMaxExternalMarks(dto.getMaxExternalMarks());
        subject.setActive(dto.isActive());
        return toSubjectDto(subjectRepository.save(subject), buildDepartmentIdMap());
    }

    @Transactional
    public SubjectDto updateSubject(Long id, SubjectDto dto, Authentication authentication) {
        requireAdmin(authentication, "update subjects");
        validateId(id, "Subject id");
        Subject existing = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + id));

        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "update subjects");
        String code = normalizeRequired(dto.getSubjectCode()).toUpperCase();
        String name = normalizeRequired(dto.getSubjectName());
        String department = resolveWriteDepartmentName(dto.getDepartmentId(), dto.getDepartment(), authentication, "move subjects");
        validateSubjectMarks(dto.getMaxInternalMarks(), dto.getMaxExternalMarks());

        if (subjectRepository.existsBySubjectCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("Subject code already exists");
        }

        existing.setSubjectCode(code);
        existing.setSubjectName(name);
        existing.setDepartment(department);
        existing.setSemester(dto.getSemester());
        existing.setCredits(dto.getCredits());
        existing.setMaxInternalMarks(dto.getMaxInternalMarks());
        existing.setMaxExternalMarks(dto.getMaxExternalMarks());
        existing.setActive(dto.isActive());
        Subject saved = subjectRepository.save(existing);

        attendanceRepository.findBySubjectEntityId(id).forEach(att -> {
            att.setSubject(name);
            attendanceRepository.save(att);
        });
        examinationRepository.findBySubjectEntityId(id).forEach(exam -> {
            exam.setSubject(name);
            exam.setDepartment(department);
            exam.setSemester(dto.getSemester());
            examinationRepository.save(exam);
        });

        return toSubjectDto(saved, buildDepartmentIdMap());
    }

    @Transactional
    public void deleteSubject(Long id, Authentication authentication) {
        requireAdmin(authentication, "delete subjects");
        validateId(id, "Subject id");
        Subject existing = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getDepartment(), authentication, userRepository, "delete subjects");

        if (assignmentRepository.existsBySubjectId(id)) {
            throw new ConflictException("Cannot delete subject with existing faculty assignments");
        }
        if (enrollmentRepository.existsBySubjectId(id)) {
            throw new ConflictException("Cannot delete subject with enrolled students");
        }
        if (attendanceRepository.existsBySubjectEntityId(id)) {
            throw new ConflictException("Cannot delete subject referenced by attendance records");
        }
        subjectRepository.deleteById(id);
    }

    // ---- Faculty Subject Assignments ----

    public List<FacultySubjectAssignmentDto> getAssignments(
            Authentication authentication,
            Long facultyIdFilter,
            Long subjectIdFilter) {
        return getAssignments(authentication, null, null, facultyIdFilter, subjectIdFilter);
    }

    public List<FacultySubjectAssignmentDto> getAssignments(
            Authentication authentication,
            Long departmentIdFilter,
            String departmentFilter,
            Long facultyIdFilter,
            Long subjectIdFilter) {

        String normalizedDeptFilter = resolveDepartmentFilterName(
                departmentIdFilter, departmentFilter, authentication, "view faculty assignments");

        List<FacultySubjectAssignment> items;
        if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            items = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
        } else {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            items = assignmentRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                    .filter(a -> AdminScopeHelper.matchesDepartment(a.getSubject().getDepartment(), restrictedDept))
                    .toList();
        }

        return items.stream()
                .filter(a -> normalizedDeptFilter == null || a.getSubject().getDepartment().equalsIgnoreCase(normalizedDeptFilter))
                .filter(a -> facultyIdFilter == null || facultyIdFilter.equals(a.getFaculty().getId()))
                .filter(a -> subjectIdFilter == null || subjectIdFilter.equals(a.getSubject().getId()))
                .map(this::toAssignmentDto)
                .toList();
    }

    @Transactional
    public FacultySubjectAssignmentDto assignSubjectToFaculty(
            FacultySubjectAssignmentDto dto,
            Authentication authentication) {
        requireAdmin(authentication, "assign subjects to faculty");
        validateId(dto.getFacultyId(), "Faculty id");
        validateId(dto.getSubjectId(), "Subject id");

        Faculty faculty = facultyRepository.findById(dto.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + dto.getFacultyId()));
        Subject subject = subjectRepository.findById(dto.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + dto.getSubjectId()));

        if (faculty.getStatus() == FacultyStatus.INACTIVE) {
            throw new BadRequestException("Cannot assign a subject to an inactive faculty member");
        }

        AdminScopeHelper.requireDepartmentAccess(subject.getDepartment(), authentication, userRepository, "assign subjects");
        AdminScopeHelper.requireDepartmentAccess(faculty.getDepartment(), authentication, userRepository, "assign faculty");

        String section = normalizeRequired(dto.getSection()).toUpperCase();
        String academicYear = normalizeRequired(dto.getAcademicYear());

        if (assignmentRepository.existsByFacultyIdAndSubjectIdAndSectionIgnoreCaseAndAcademicYearIgnoreCase(
                faculty.getId(), subject.getId(), section, academicYear)) {
            throw new ConflictException("This faculty member is already assigned to the selected subject, section, and academic year");
        }

        FacultySubjectAssignment entity = new FacultySubjectAssignment();
        entity.setFaculty(faculty);
        entity.setSubject(subject);
        entity.setSection(section);
        entity.setAcademicYear(academicYear);
        return toAssignmentDto(assignmentRepository.save(entity));
    }

    @Transactional
    public void deleteAssignment(Long id, Authentication authentication) {
        requireAdmin(authentication, "remove faculty subject assignments");
        validateId(id, "Assignment id");
        FacultySubjectAssignment existing = assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(
                existing.getSubject().getDepartment(),
                authentication,
                userRepository,
                "delete faculty assignments");
        assignmentRepository.deleteById(id);
    }

    // ---- Student Subject Enrollments ----

    public List<StudentSubjectEnrollmentDto> getEnrollments(
            Authentication authentication,
            Long subjectIdFilter,
            String sectionFilter,
            Long studentIdFilter) {
        return getEnrollments(authentication, null, null, subjectIdFilter, sectionFilter, studentIdFilter);
    }

    public List<StudentSubjectEnrollmentDto> getEnrollments(
            Authentication authentication,
            Long departmentIdFilter,
            String departmentFilter,
            Long subjectIdFilter,
            String sectionFilter,
            Long studentIdFilter) {

        String normalizedDeptFilter = resolveDepartmentFilterName(
                departmentIdFilter, departmentFilter, authentication, "view student enrollments");
        String normalizedSection = normalizeOptional(sectionFilter);
        List<StudentSubjectEnrollment> items;

        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            items = enrollmentRepository.findByStudentIdOrderByIdAsc(ownStudent.getId());
        } else if (hasRole(authentication, "ROLE_FACULTY")) {
            Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId());
            if (subjectIdFilter != null) {
                boolean isAssigned = assignments.stream()
                        .anyMatch(a -> a.getSubject().getId().equals(subjectIdFilter)
                                && (normalizedSection == null || a.getSection().equalsIgnoreCase(normalizedSection)));
                if (!isAssigned) {
                    throw new AccessDeniedException("Faculty can view enrolled students only for their assigned subjects and sections");
                }
                items = enrollmentRepository.findBySubjectIdOrderByIdAsc(subjectIdFilter);
            } else {
                Set<Long> assignedSubjectIds = assignments.stream()
                        .map(a -> a.getSubject().getId())
                        .collect(Collectors.toSet());
                items = enrollmentRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                        .filter(e -> assignedSubjectIds.contains(e.getSubject().getId()))
                        .toList();
            }
        } else {
            Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
            items = enrollmentRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                    .filter(e -> AdminScopeHelper.matchesDepartment(e.getSubject().getDepartment(), restrictedDept)
                            && AdminScopeHelper.matchesDepartment(e.getStudent().getDepartment(), restrictedDept))
                    .toList();
        }

        return items.stream()
                .filter(e -> normalizedDeptFilter == null || e.getSubject().getDepartment().equalsIgnoreCase(normalizedDeptFilter))
                .filter(e -> subjectIdFilter == null || subjectIdFilter.equals(e.getSubject().getId()))
                .filter(e -> studentIdFilter == null || studentIdFilter.equals(e.getStudent().getId()))
                .filter(e -> normalizedSection == null
                        || (e.getSection() != null && e.getSection().equalsIgnoreCase(normalizedSection))
                        || (e.getStudent().getSection() != null && e.getStudent().getSection().equalsIgnoreCase(normalizedSection)))
                .map(this::toEnrollmentDto)
                .toList();
    }

    @Transactional
    public StudentSubjectEnrollmentDto enrollStudent(StudentSubjectEnrollmentDto dto, Authentication authentication) {
        requireAdmin(authentication, "enroll students into subjects");
        validateId(dto.getStudentId(), "Student id");
        validateId(dto.getSubjectId(), "Subject id");

        Student student = studentRepository.findById(dto.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + dto.getStudentId()));
        Subject subject = subjectRepository.findById(dto.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + dto.getSubjectId()));

        AdminScopeHelper.requireDepartmentAccess(student.getDepartment(), authentication, userRepository, "enroll students");
        AdminScopeHelper.requireDepartmentAccess(subject.getDepartment(), authentication, userRepository, "enroll students in subject");

        if (enrollmentRepository.existsByStudentIdAndSubjectId(student.getId(), subject.getId())) {
            throw new ConflictException("Student is already enrolled in this subject");
        }

        String section = normalizeOptional(dto.getSection());
        if (section == null) {
            section = normalizeOptional(student.getSection());
        } else {
            section = section.toUpperCase();
        }

        StudentSubjectEnrollment entity = new StudentSubjectEnrollment();
        entity.setStudent(student);
        entity.setSubject(subject);
        entity.setSection(section);
        return toEnrollmentDto(enrollmentRepository.save(entity));
    }

    @Transactional
    public void deleteEnrollment(Long id, Authentication authentication) {
        requireAdmin(authentication, "remove student subject enrollments");
        validateId(id, "Enrollment id");
        StudentSubjectEnrollment existing = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(existing.getStudent().getDepartment(), authentication, userRepository, "remove student enrollments");
        AdminScopeHelper.requireDepartmentAccess(existing.getSubject().getDepartment(), authentication, userRepository, "remove subject enrollments");
        enrollmentRepository.deleteById(id);
    }

    // ---- Student Academic Dashboard (Enrolled Subjects, Subject Attendance & Marks, Timetable) ----

    public StudentAcademicDashboardDto getStudentAcademicOverview(Authentication authentication) {
        Student student = resolveAuthenticatedStudent(authentication);

        List<StudentSubjectEnrollment> enrollments = enrollmentRepository.findByStudentIdOrderByIdAsc(student.getId());
        List<StudentSubjectEnrollmentDto> enrolledDtos = enrollments.stream()
                .map(this::toEnrollmentDto)
                .toList();

        List<Attendance> attendanceRecords = attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(student.getId());
        Map<String, SubjectAttendanceBreakdownDto> breakdownMap = new LinkedHashMap<>();

        for (StudentSubjectEnrollment enrollment : enrollments) {
            Subject subject = enrollment.getSubject();
            String key = subject.getSubjectName().trim().toLowerCase();
            SubjectAttendanceBreakdownDto item = new SubjectAttendanceBreakdownDto();
            item.setSubjectId(subject.getId());
            item.setSubjectCode(subject.getSubjectCode());
            item.setSubjectName(subject.getSubjectName());
            breakdownMap.put(key, item);
        }

        for (Attendance record : attendanceRecords) {
            String key = record.getSubject().trim().toLowerCase();
            SubjectAttendanceBreakdownDto item = breakdownMap.computeIfAbsent(key, k -> {
                SubjectAttendanceBreakdownDto created = new SubjectAttendanceBreakdownDto();
                if (record.getSubjectEntity() != null) {
                    created.setSubjectId(record.getSubjectEntity().getId());
                    created.setSubjectCode(record.getSubjectEntity().getSubjectCode());
                }
                created.setSubjectName(record.getSubject());
                return created;
            });
            item.setTotalClasses(item.getTotalClasses() + 1);
            if (record.getStatus() == AttendanceStatus.PRESENT) {
                item.setPresentCount(item.getPresentCount() + 1);
                item.setAttendedClasses(item.getAttendedClasses() + 1);
            } else if (record.getStatus() == AttendanceStatus.LATE) {
                item.setLateCount(item.getLateCount() + 1);
                item.setAttendedClasses(item.getAttendedClasses() + 1);
            } else {
                item.setAbsentCount(item.getAbsentCount() + 1);
            }
        }

        List<SubjectAttendanceBreakdownDto> subjectAttendance = new ArrayList<>();
        long overallTotal = 0;
        long overallAttended = 0;
        long overallAbsent = 0;

        for (SubjectAttendanceBreakdownDto item : breakdownMap.values()) {
            double pct = item.getTotalClasses() == 0
                    ? 0.0
                    : Math.round((item.getAttendedClasses() * 10000.0) / item.getTotalClasses()) / 100.0;
            item.setAttendancePercentage(pct);
            subjectAttendance.add(item);

            overallTotal += item.getTotalClasses();
            overallAttended += item.getAttendedClasses();
            overallAbsent += item.getAbsentCount();
        }

        double overallPct = overallTotal == 0
                ? 0.0
                : Math.round((overallAttended * 10000.0) / overallTotal) / 100.0;

        List<ExamResultDto> marks = examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(student.getId())
                .stream()
                .map(this::toExamResultDto)
                .toList();

        List<TimetableEntryDto> timetable = timetableEntryRepository
                .findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
                        student.getDepartment(), student.getSemester())
                .stream()
                .filter(entry -> student.getSection() == null
                        || student.getSection().isBlank()
                        || entry.getSection().equalsIgnoreCase(student.getSection().trim()))
                .map(this::toTimetableDto)
                .toList();

        StudentAcademicDashboardDto dashboard = new StudentAcademicDashboardDto();
        dashboard.setStudentId(student.getId());
        dashboard.setRollNumber(student.getRollNumber());
        dashboard.setStudentName(student.getName());
        dashboard.setDepartment(student.getDepartment());
        dashboard.setSemester(student.getSemester());
        dashboard.setSection(student.getSection());
        dashboard.setTotalClasses(overallTotal);
        dashboard.setAttendedClasses(overallAttended);
        dashboard.setAbsentClasses(overallAbsent);
        dashboard.setOverallAttendancePercentage(overallPct);
        dashboard.setEnrolledSubjects(enrolledDtos);
        dashboard.setSubjectAttendance(subjectAttendance);
        dashboard.setMarksAndResults(marks);
        dashboard.setTimetable(timetable);
        return dashboard;
    }

    // ---- Validation & Mapping Helpers ----

    private void requireGlobalAdmin(Authentication authentication, String action) {
        requireAdmin(authentication, action);
        if (AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository).isPresent()) {
            throw new AccessDeniedException("Only Global Administrators can " + action);
        }
    }

    private void requireAdmin(Authentication authentication, String action) {
        if (!AdminScopeHelper.isAdmin(authentication)) {
            throw new AccessDeniedException("Administrator permission is required to " + action);
        }
    }

    private String resolveWriteDepartmentName(
            Long departmentId,
            String rawDepartment,
            Authentication authentication,
            String action) {
        String normalizedDept = normalizeOptional(rawDepartment);
        String resolved;
        if (departmentId != null) {
            validateId(departmentId, "Department id");
            AcademicDepartment dept = departmentRepository.findById(departmentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Academic department not found with id: " + departmentId));
            if (!dept.isActive()) {
                throw new BadRequestException("Selected academic department is inactive");
            }
            if (normalizedDept != null && !dept.getName().equalsIgnoreCase(normalizedDept)) {
                throw new BadRequestException("Department name does not match the selected departmentId");
            }
            resolved = dept.getName();
        } else if (normalizedDept != null) {
            resolved = normalizedDept;
        } else {
            throw new BadRequestException("Department selection is required");
        }
        AdminScopeHelper.requireDepartmentAccess(resolved, authentication, userRepository, action);
        return resolved;
    }

    private String resolveDepartmentFilterName(
            Long departmentId,
            String rawDepartment,
            Authentication authentication,
            String action) {
        String normalizedDept = normalizeOptional(rawDepartment);
        String resolved = null;
        if (departmentId != null) {
            validateId(departmentId, "Department id");
            AcademicDepartment dept = departmentRepository.findById(departmentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Academic department not found with id: " + departmentId));
            if (normalizedDept != null && !dept.getName().equalsIgnoreCase(normalizedDept)) {
                throw new BadRequestException("Department name does not match the selected departmentId");
            }
            resolved = dept.getName();
        } else if (normalizedDept != null) {
            resolved = normalizedDept;
        }

        if (resolved != null && authentication != null) {
            if (hasRole(authentication, "ROLE_ADMIN")) {
                AdminScopeHelper.requireDepartmentAccess(resolved, authentication, userRepository, action);
            } else if (hasRole(authentication, "ROLE_FACULTY")) {
                Faculty ownFaculty = resolveAuthenticatedFaculty(authentication);
                Set<String> allowedDepartments = assignmentRepository.findByFacultyIdOrderByIdAsc(ownFaculty.getId()).stream()
                        .map(a -> a.getSubject().getDepartment().trim().toLowerCase())
                        .collect(Collectors.toSet());
                allowedDepartments.add(ownFaculty.getDepartment().trim().toLowerCase());
                if (!allowedDepartments.contains(resolved.trim().toLowerCase())) {
                    throw new AccessDeniedException("Faculty cannot access another department: " + resolved);
                }
            } else if (hasRole(authentication, "ROLE_STUDENT")) {
                Student ownStudent = resolveAuthenticatedStudent(authentication);
                if (!ownStudent.getDepartment().equalsIgnoreCase(resolved)) {
                    throw new AccessDeniedException("Students can access only their own department");
                }
            }
        }
        return resolved;
    }

    private Map<String, Long> buildDepartmentIdMap() {
        Map<String, Long> map = new LinkedHashMap<>();
        List<AcademicDepartment> all = departmentRepository.findAllByOrderByNameAsc();
        if (all != null) {
            for (AcademicDepartment dept : all) {
                map.put(dept.getName().trim().toLowerCase(), dept.getId());
            }
        }
        return map;
    }

    private void validateSubjectMarks(Integer maxInternal, Integer maxExternal) {
        if (maxInternal == null || maxInternal < 0 || maxExternal == null || maxExternal < 0) {
            throw new BadRequestException("Internal and external maximum marks must be non-negative");
        }
        if (maxInternal + maxExternal <= 0) {
            throw new BadRequestException("Total subject marks (internal + external) must be greater than zero");
        }
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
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

    private AcademicDepartmentDto toDepartmentDto(AcademicDepartment dept) {
        AcademicDepartmentDto dto = new AcademicDepartmentDto();
        dto.setId(dept.getId());
        dto.setCode(dept.getCode());
        dto.setName(dept.getName());
        dto.setActive(dept.isActive());
        dto.setCreatedAt(dept.getCreatedAt());
        return dto;
    }

    private AcademicSectionDto toSectionDto(AcademicSection section, Map<String, Long> deptIdMap) {
        AcademicSectionDto dto = new AcademicSectionDto();
        dto.setId(section.getId());
        dto.setDepartmentId(deptIdMap.get(section.getDepartment().trim().toLowerCase()));
        dto.setDepartment(section.getDepartment());
        dto.setSemester(section.getSemester());
        dto.setSectionName(section.getSectionName());
        dto.setActive(section.isActive());
        dto.setCreatedAt(section.getCreatedAt());
        return dto;
    }

    private SubjectDto toSubjectDto(Subject subject, Map<String, Long> deptIdMap) {
        SubjectDto dto = new SubjectDto();
        dto.setId(subject.getId());
        dto.setSubjectCode(subject.getSubjectCode());
        dto.setSubjectName(subject.getSubjectName());
        dto.setDepartmentId(deptIdMap.get(subject.getDepartment().trim().toLowerCase()));
        dto.setDepartment(subject.getDepartment());
        dto.setSemester(subject.getSemester());
        dto.setCredits(subject.getCredits());
        dto.setMaxInternalMarks(subject.getMaxInternalMarks());
        dto.setMaxExternalMarks(subject.getMaxExternalMarks());
        dto.setActive(subject.isActive());
        return dto;
    }

    private FacultySubjectAssignmentDto toAssignmentDto(FacultySubjectAssignment a) {
        FacultySubjectAssignmentDto dto = new FacultySubjectAssignmentDto();
        dto.setId(a.getId());
        dto.setFacultyId(a.getFaculty().getId());
        dto.setFacultyCode(a.getFaculty().getFacultyId());
        dto.setFacultyName(a.getFaculty().getName());
        dto.setFacultyDepartment(a.getFaculty().getDepartment());
        dto.setSubjectId(a.getSubject().getId());
        dto.setSubjectCode(a.getSubject().getSubjectCode());
        dto.setSubjectName(a.getSubject().getSubjectName());
        dto.setDepartment(a.getSubject().getDepartment());
        dto.setSemester(a.getSubject().getSemester());
        dto.setMaxInternalMarks(a.getSubject().getMaxInternalMarks());
        dto.setMaxExternalMarks(a.getSubject().getMaxExternalMarks());
        dto.setSection(a.getSection());
        dto.setAcademicYear(a.getAcademicYear());
        return dto;
    }

    private StudentSubjectEnrollmentDto toEnrollmentDto(StudentSubjectEnrollment e) {
        StudentSubjectEnrollmentDto dto = new StudentSubjectEnrollmentDto();
        dto.setId(e.getId());
        dto.setStudentId(e.getStudent().getId());
        dto.setStudentRollNumber(e.getStudent().getRollNumber());
        dto.setStudentName(e.getStudent().getName());
        dto.setStudentDepartment(e.getStudent().getDepartment());
        dto.setStudentSemester(e.getStudent().getSemester());
        dto.setStudentSection(e.getStudent().getSection());
        dto.setSubjectId(e.getSubject().getId());
        dto.setSubjectCode(e.getSubject().getSubjectCode());
        dto.setSubjectName(e.getSubject().getSubjectName());
        dto.setSubjectDepartment(e.getSubject().getDepartment());
        dto.setSubjectSemester(e.getSubject().getSemester());
        dto.setCredits(e.getSubject().getCredits());
        dto.setMaxInternalMarks(e.getSubject().getMaxInternalMarks());
        dto.setMaxExternalMarks(e.getSubject().getMaxExternalMarks());
        dto.setSection(e.getSection());
        return dto;
    }

    private ExamResultDto toExamResultDto(ExamResult result) {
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

    private TimetableEntryDto toTimetableDto(TimetableEntry entry) {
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
}
