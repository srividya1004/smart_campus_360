package com.smartcampus.service;

import com.smartcampus.dto.ApplicationStatusUpdateDto;
import com.smartcampus.dto.PlacementApplicationDto;
import com.smartcampus.dto.PlacementCompanyDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.entity.DriveStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.PlacementApplication;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.DriveSkillRequirementRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.PlacementApplicationRepository;
import com.smartcampus.repository.PlacementCompanyRepository;
import com.smartcampus.repository.PlacementDriveRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PlacementService {

    private final PlacementCompanyRepository companyRepository;
    private final PlacementDriveRepository driveRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final DriveSkillRequirementRepository driveRequirementRepository;
    private final StudentRepository studentRepository;
    private final ExamResultRepository examResultRepository;
    private final UserRepository userRepository;

    public PlacementService(
            PlacementCompanyRepository companyRepository,
            PlacementDriveRepository driveRepository,
            PlacementApplicationRepository applicationRepository,
            DriveSkillRequirementRepository driveRequirementRepository,
            StudentRepository studentRepository,
            ExamResultRepository examResultRepository,
            UserRepository userRepository) {
        this.companyRepository = companyRepository;
        this.driveRepository = driveRepository;
        this.applicationRepository = applicationRepository;
        this.driveRequirementRepository = driveRequirementRepository;
        this.studentRepository = studentRepository;
        this.examResultRepository = examResultRepository;
        this.userRepository = userRepository;
    }

    // ---- Companies ----

    public List<PlacementCompanyDto> getAllCompanies() {
        return companyRepository.findAll(Sort.by(Sort.Direction.ASC, "companyName"))
                .stream()
                .map(this::toCompanyDto)
                .toList();
    }

    public PlacementCompanyDto getCompanyById(Long id) {
        validateId(id, "Company id");
        PlacementCompany company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement company not found with id: " + id));
        return toCompanyDto(company);
    }

    @Transactional
    public PlacementCompanyDto createCompany(PlacementCompanyDto dto) {
        String name = normalizeRequired(dto.getCompanyName());
        if (companyRepository.existsByCompanyNameIgnoreCase(name)) {
            throw new ConflictException("Company '" + name + "' already exists");
        }

        PlacementCompany entity = new PlacementCompany();
        applyCompanyFields(dto, entity, name);
        return toCompanyDto(companyRepository.save(entity));
    }

    @Transactional
    public PlacementCompanyDto updateCompany(Long id, PlacementCompanyDto dto) {
        validateId(id, "Company id");
        PlacementCompany existing = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement company not found with id: " + id));

        String name = normalizeRequired(dto.getCompanyName());
        if (companyRepository.existsByCompanyNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Company '" + name + "' already exists");
        }

        applyCompanyFields(dto, existing, name);
        return toCompanyDto(companyRepository.save(existing));
    }

    @Transactional
    public void deleteCompany(Long id) {
        validateId(id, "Company id");
        if (!companyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Placement company not found with id: " + id);
        }
        if (driveRepository.existsByCompanyId(id)) {
            throw new ConflictException("Cannot delete company with existing placement drives");
        }
        companyRepository.deleteById(id);
    }

    // ---- Drives ----

    public List<PlacementDriveDto> getDrives(Authentication authentication) {
        List<PlacementDrive> allDrives = driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc();
        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student student = resolveAuthenticatedStudent(authentication);
            Set<Long> appliedDriveIds = applicationRepository
                    .findByStudentIdOrderByApplicationDateDescIdDesc(student.getId())
                    .stream()
                    .map(app -> app.getPlacementDrive().getId())
                    .collect(Collectors.toSet());

            LocalDate today = LocalDate.now();
            return allDrives.stream()
                    .filter(drive -> drive.getStatus() == DriveStatus.OPEN)
                    .filter(drive -> !today.isAfter(drive.getApplicationDeadline()))
                    .filter(drive -> isDepartmentEligible(student, drive))
                    .filter(drive -> student.getSemester() != null
                            && student.getSemester() >= drive.getEligibleSemester())
                    .map(drive -> {
                        PlacementDriveDto dto = toDriveDto(drive);
                        dto.setAlreadyApplied(appliedDriveIds.contains(drive.getId()));
                        return dto;
                    })
                    .toList();
        }

        return allDrives.stream().map(this::toDriveDto).toList();
    }

    public PlacementDriveDto getDriveById(Long id, Authentication authentication) {
        validateId(id, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        PlacementDriveDto dto = toDriveDto(drive);
        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student student = resolveAuthenticatedStudent(authentication);
            dto.setAlreadyApplied(
                    applicationRepository.existsByStudentIdAndPlacementDriveId(student.getId(), drive.getId()));
        }
        return dto;
    }

    @Transactional
    public PlacementDriveDto createDrive(PlacementDriveDto dto) {
        validateDriveDates(dto.getApplicationDeadline(), dto.getDriveDate());
        PlacementCompany company = findCompany(dto.getCompanyId());

        PlacementDrive entity = new PlacementDrive();
        applyDriveFields(dto, entity, company);
        return toDriveDto(driveRepository.save(entity));
    }

    @Transactional
    public PlacementDriveDto updateDrive(Long id, PlacementDriveDto dto) {
        validateId(id, "Drive id");
        PlacementDrive existing = driveRepository.findWithCompanyById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));

        validateDriveDates(dto.getApplicationDeadline(), dto.getDriveDate());
        PlacementCompany company = findCompany(dto.getCompanyId());

        applyDriveFields(dto, existing, company);
        return toDriveDto(driveRepository.save(existing));
    }

    @Transactional
    public void deleteDrive(Long id) {
        validateId(id, "Drive id");
        if (!driveRepository.existsById(id)) {
            throw new ResourceNotFoundException("Placement drive not found with id: " + id);
        }
        if (applicationRepository.existsByPlacementDriveId(id)) {
            throw new ConflictException("Cannot delete placement drive with existing student applications");
        }
        if (driveRequirementRepository.existsByPlacementDriveId(id)) {
            throw new ConflictException("Cannot delete placement drive with existing skill requirements");
        }
        driveRepository.deleteById(id);
    }

    // ---- Applications ----

    public List<PlacementApplicationDto> getApplications(Authentication authentication, Long driveIdFilter) {
        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            return applicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(ownStudent.getId())
                    .stream()
                    .filter(app -> driveIdFilter == null || driveIdFilter.equals(app.getPlacementDrive().getId()))
                    .map(this::toApplicationDto)
                    .toList();
        }

        List<PlacementApplication> list;
        if (driveIdFilter != null) {
            validateId(driveIdFilter, "Drive id");
            list = applicationRepository.findByPlacementDriveIdOrderByApplicationDateDescIdDesc(driveIdFilter);
        } else {
            list = applicationRepository.findAllByOrderByApplicationDateDescIdDesc();
        }
        return list.stream().map(this::toApplicationDto).toList();
    }

    public PlacementApplicationDto getApplicationById(Long id, Authentication authentication) {
        validateId(id, "Application id");
        PlacementApplication app = applicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement application not found with id: " + id));

        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (!app.getStudent().getId().equals(ownStudent.getId())) {
                throw new AccessDeniedException("Students can view only their own placement applications");
            }
        }
        return toApplicationDto(app);
    }

    @Transactional
    public PlacementApplicationDto applyToDrive(PlacementApplicationDto dto, Authentication authentication) {
        validateId(dto.getDriveId(), "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(dto.getDriveId())
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + dto.getDriveId()));

        Student student;
        if (hasRole(authentication, "ROLE_STUDENT")) {
            student = resolveAuthenticatedStudent(authentication);
            if (dto.getStudentId() != null && !dto.getStudentId().equals(student.getId())) {
                throw new AccessDeniedException("Students can apply only for themselves");
            }
        } else {
            validateId(dto.getStudentId(), "Student id");
            student = studentRepository.findById(dto.getStudentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + dto.getStudentId()));
        }

        if (drive.getStatus() != DriveStatus.OPEN) {
            throw new BadRequestException("This placement drive is not open for applications");
        }

        LocalDate today = LocalDate.now();
        if (today.isAfter(drive.getApplicationDeadline())) {
            throw new BadRequestException(
                    "Application deadline (" + drive.getApplicationDeadline() + ") has passed");
        }

        if (!isDepartmentEligible(student, drive)) {
            throw new BadRequestException(
                    "Department '" + student.getDepartment() + "' is not eligible (required: "
                            + drive.getEligibleDepartment() + ")");
        }

        if (student.getSemester() == null || student.getSemester() < drive.getEligibleSemester()) {
            throw new BadRequestException(
                    "Minimum eligible semester is " + drive.getEligibleSemester());
        }

        double effectiveCgpa = resolveEffectiveCgpa(dto.getCgpa(), student);
        if (effectiveCgpa < drive.getMinimumCgpa()) {
            throw new BadRequestException(
                    "Minimum required CGPA is " + drive.getMinimumCgpa() + " (provided: " + effectiveCgpa + ")");
        }

        if (applicationRepository.existsByStudentIdAndPlacementDriveId(student.getId(), drive.getId())) {
            throw new ConflictException("You have already applied to this placement drive");
        }

        PlacementApplication application = new PlacementApplication();
        application.setStudent(student);
        application.setPlacementDrive(drive);
        application.setApplicationDate(today);
        application.setStudentCgpa(effectiveCgpa);
        application.setStatus(ApplicationStatus.APPLIED);

        return toApplicationDto(applicationRepository.save(application));
    }

    @Transactional
    public PlacementApplicationDto updateApplicationStatus(Long id, ApplicationStatusUpdateDto dto) {
        validateId(id, "Application id");
        PlacementApplication app = applicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement application not found with id: " + id));
        app.setStatus(dto.getStatus());
        return toApplicationDto(applicationRepository.save(app));
    }

    @Transactional
    public void deleteApplication(Long id) {
        validateId(id, "Application id");
        if (!applicationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Placement application not found with id: " + id);
        }
        applicationRepository.deleteById(id);
    }

    // ---- Helpers ----

    private double resolveEffectiveCgpa(Double providedCgpa, Student student) {
        if (providedCgpa != null) {
            if (providedCgpa < 0.0 || providedCgpa > 10.0) {
                throw new BadRequestException("CGPA must be between 0.0 and 10.0");
            }
            return Math.round(providedCgpa * 100.0) / 100.0;
        }
        List<ExamResult> results = examResultRepository
                .findByStudentIdOrderByExaminationExamDateDescIdDesc(student.getId());
        if (results.isEmpty()) {
            throw new BadRequestException("Please provide your current CGPA (0.0 - 10.0) to apply");
        }
        double avgPercent = results.stream()
                .mapToDouble(ExamResult::getPercentage)
                .average()
                .orElse(0.0);
        return Math.round((avgPercent / 10.0) * 100.0) / 100.0;
    }

    private boolean isDepartmentEligible(Student student, PlacementDrive drive) {
        String eligibleDept = drive.getEligibleDepartment();
        if (eligibleDept == null || eligibleDept.isBlank() || "ALL".equalsIgnoreCase(eligibleDept.trim())) {
            return true;
        }
        return student.getDepartment() != null
                && student.getDepartment().trim().equalsIgnoreCase(eligibleDept.trim());
    }

    private void validateDriveDates(LocalDate applicationDeadline, LocalDate driveDate) {
        if (applicationDeadline == null || driveDate == null || driveDate.isBefore(applicationDeadline)) {
            throw new BadRequestException("Drive date cannot be before application deadline");
        }
    }

    private PlacementCompany findCompany(Long companyId) {
        validateId(companyId, "Company id");
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement company not found with id: " + companyId));
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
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

    private void applyCompanyFields(PlacementCompanyDto dto, PlacementCompany target, String name) {
        target.setCompanyName(name);
        target.setLocation(normalizeRequired(dto.getLocation()));
        target.setWebsite(normalizeOptional(dto.getWebsite()));
        target.setDescription(normalizeOptional(dto.getDescription()));
    }

    private void applyDriveFields(PlacementDriveDto dto, PlacementDrive target, PlacementCompany company) {
        target.setCompany(company);
        target.setJobRole(normalizeRequired(dto.getJobRole()));
        target.setEligibilityCriteria(normalizeRequired(dto.getEligibilityCriteria()));
        target.setMinimumCgpa(Math.round(dto.getMinimumCgpa() * 100.0) / 100.0);
        target.setEligibleDepartment(normalizeRequired(dto.getEligibleDepartment()));
        target.setEligibleSemester(dto.getEligibleSemester());
        target.setApplicationDeadline(dto.getApplicationDeadline());
        target.setDriveDate(dto.getDriveDate());
        target.setStatus(dto.getStatus() != null ? dto.getStatus() : DriveStatus.OPEN);
    }

    private PlacementCompanyDto toCompanyDto(PlacementCompany company) {
        PlacementCompanyDto dto = new PlacementCompanyDto();
        dto.setId(company.getId());
        dto.setCompanyName(company.getCompanyName());
        dto.setLocation(company.getLocation());
        dto.setWebsite(company.getWebsite());
        dto.setDescription(company.getDescription());
        return dto;
    }

    private PlacementDriveDto toDriveDto(PlacementDrive drive) {
        PlacementDriveDto dto = new PlacementDriveDto();
        dto.setId(drive.getId());
        dto.setCompanyId(drive.getCompany().getId());
        dto.setCompanyName(drive.getCompany().getCompanyName());
        dto.setCompanyLocation(drive.getCompany().getLocation());
        dto.setJobRole(drive.getJobRole());
        dto.setEligibilityCriteria(drive.getEligibilityCriteria());
        dto.setMinimumCgpa(drive.getMinimumCgpa());
        dto.setEligibleDepartment(drive.getEligibleDepartment());
        dto.setEligibleSemester(drive.getEligibleSemester());
        dto.setApplicationDeadline(drive.getApplicationDeadline());
        dto.setDriveDate(drive.getDriveDate());
        dto.setStatus(drive.getStatus());
        return dto;
    }

    private PlacementApplicationDto toApplicationDto(PlacementApplication app) {
        PlacementApplicationDto dto = new PlacementApplicationDto();
        dto.setId(app.getId());
        dto.setStudentId(app.getStudent().getId());
        dto.setStudentName(app.getStudent().getName());
        dto.setStudentRollNumber(app.getStudent().getRollNumber());
        dto.setStudentDepartment(app.getStudent().getDepartment());
        dto.setStudentSemester(app.getStudent().getSemester());
        dto.setDriveId(app.getPlacementDrive().getId());
        dto.setCompanyName(app.getPlacementDrive().getCompany().getCompanyName());
        dto.setJobRole(app.getPlacementDrive().getJobRole());
        dto.setDriveDate(app.getPlacementDrive().getDriveDate());
        dto.setApplicationDate(app.getApplicationDate());
        dto.setCgpa(app.getStudentCgpa());
        dto.setStatus(app.getStatus());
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
