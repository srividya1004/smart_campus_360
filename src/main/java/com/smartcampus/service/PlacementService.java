package com.smartcampus.service;

import com.smartcampus.dto.ApplicationStatusUpdateDto;
import com.smartcampus.dto.PlacementApplicationDto;
import com.smartcampus.dto.PlacementCompanyDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.dto.PlacementEligibilityDto;
import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.entity.DriveStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Notification;
import com.smartcampus.entity.NotificationTargetRole;
import com.smartcampus.entity.PlacementApplication;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.DriveSkillRequirementRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.NotificationRepository;
import com.smartcampus.repository.PlacementApplicationRepository;
import com.smartcampus.repository.PlacementCompanyRepository;
import com.smartcampus.repository.PlacementDriveRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import com.smartcampus.security.AdminScopeHelper;
import com.smartcampus.service.PlacementFileStorageService.StoredFileMetadata;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private final NotificationRepository notificationRepository;
    private final PlacementFileStorageService fileStorageService;
    private final PlacementExcelExportService excelExportService;

    public PlacementService(
            PlacementCompanyRepository companyRepository,
            PlacementDriveRepository driveRepository,
            PlacementApplicationRepository applicationRepository,
            DriveSkillRequirementRepository driveRequirementRepository,
            StudentRepository studentRepository,
            ExamResultRepository examResultRepository,
            UserRepository userRepository,
            NotificationRepository notificationRepository,
            PlacementFileStorageService fileStorageService,
            PlacementExcelExportService excelExportService) {
        this.companyRepository = companyRepository;
        this.driveRepository = driveRepository;
        this.applicationRepository = applicationRepository;
        this.driveRequirementRepository = driveRequirementRepository;
        this.studentRepository = studentRepository;
        this.examResultRepository = examResultRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.fileStorageService = fileStorageService;
        this.excelExportService = excelExportService;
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
        return updateCompany(id, dto, null);
    }

    @Transactional
    public PlacementCompanyDto updateCompany(Long id, PlacementCompanyDto dto, Authentication authentication) {
        validateId(id, "Company id");
        PlacementCompany existing = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement company not found with id: " + id));
        enforceCompanyAdminScope(id, authentication, "update company");

        String name = normalizeRequired(dto.getCompanyName());
        if (companyRepository.existsByCompanyNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Company '" + name + "' already exists");
        }

        applyCompanyFields(dto, existing, name);
        return toCompanyDto(companyRepository.save(existing));
    }

    @Transactional
    public void deleteCompany(Long id) {
        deleteCompany(id, null);
    }

    @Transactional
    public void deleteCompany(Long id, Authentication authentication) {
        validateId(id, "Company id");
        if (!companyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Placement company not found with id: " + id);
        }
        enforceCompanyAdminScope(id, authentication, "delete company");
        if (driveRepository.existsByCompanyId(id)) {
            throw new ConflictException("Cannot delete company with existing placement drives");
        }
        companyRepository.deleteById(id);
    }

    // ---- Drives ----

    public List<PlacementDriveDto> getDrives(Authentication authentication) {
        return getDrives(authentication, false);
    }

    public List<PlacementDriveDto> getDrives(Authentication authentication, boolean includeIneligibleForStudent) {
        List<PlacementDrive> allDrives = driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc();
        Map<Long, Long> applicantCounts = applicationRepository.findAllByOrderByApplicationDateDescIdDesc()
                .stream()
                .collect(Collectors.groupingBy(app -> app.getPlacementDrive().getId(), Collectors.counting()));

        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student student = resolveAuthenticatedStudent(authentication);
            Set<Long> appliedDriveIds = applicationRepository
                    .findByStudentIdOrderByApplicationDateDescIdDesc(student.getId())
                    .stream()
                    .map(app -> app.getPlacementDrive().getId())
                    .collect(Collectors.toSet());
            AcademicProfileSnapshot snapshot = computeAcademicSnapshot(student);
            LocalDate today = LocalDate.now();

            return allDrives.stream()
                    .filter(drive -> includeIneligibleForStudent || (
                            drive.getStatus() == DriveStatus.OPEN
                                    && !today.isAfter(drive.getApplicationDeadline())
                                    && isDepartmentEligible(student, drive)
                                    && isSemesterEligible(student, drive)))
                    .map(drive -> {
                        PlacementDriveDto dto = toDriveDto(drive, 0L);
                        boolean applied = appliedDriveIds.contains(drive.getId());
                        dto.setAlreadyApplied(applied);
                        EligibilityEvaluation eval = evaluateEligibility(drive, student, snapshot, null, null, applied);
                        dto.setEligibleForStudent(eval.eligible());
                        dto.setEligibilityStatusMessage(eval.summary());
                        dto.setStudentComputedCgpa(snapshot.computedCgpa());
                        dto.setStudentActiveBacklogs(snapshot.activeBacklogs());
                        return dto;
                    })
                    .toList();
        }

        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        return allDrives.stream()
                .filter(drive -> restrictedDept.isEmpty() || isDriveAccessibleToDepartmentAdmin(drive, restrictedDept.get()))
                .map(drive -> toDriveDto(drive, applicantCounts.getOrDefault(drive.getId(), 0L)))
                .toList();
    }

    public PlacementDriveDto getDriveById(Long id, Authentication authentication) {
        validateId(id, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        enforceDriveAdminScope(drive, authentication, "view placement drive");

        long applicantCount = hasRole(authentication, "ROLE_STUDENT")
                ? 0L
                : applicationRepository.findByPlacementDriveIdOrderByApplicationDateDescIdDesc(id).size();
        PlacementDriveDto dto = toDriveDto(drive, applicantCount);

        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student student = resolveAuthenticatedStudent(authentication);
            boolean applied = applicationRepository.existsByStudentIdAndPlacementDriveId(student.getId(), drive.getId());
            AcademicProfileSnapshot snapshot = computeAcademicSnapshot(student);
            EligibilityEvaluation eval = evaluateEligibility(drive, student, snapshot, null, null, applied);
            dto.setAlreadyApplied(applied);
            dto.setEligibleForStudent(eval.eligible());
            dto.setEligibilityStatusMessage(eval.summary());
            dto.setStudentComputedCgpa(snapshot.computedCgpa());
            dto.setStudentActiveBacklogs(snapshot.activeBacklogs());
        }
        return dto;
    }

    public PlacementEligibilityDto checkStudentEligibility(Long driveId, Authentication authentication) {
        validateId(driveId, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));
        Student student = resolveAuthenticatedStudent(authentication);
        boolean alreadyApplied = applicationRepository.existsByStudentIdAndPlacementDriveId(student.getId(), driveId);
        AcademicProfileSnapshot snapshot = computeAcademicSnapshot(student);
        EligibilityEvaluation eval = evaluateEligibility(drive, student, snapshot, null, null, alreadyApplied);

        PlacementEligibilityDto dto = new PlacementEligibilityDto();
        dto.setDriveId(driveId);
        dto.setEligible(eval.eligible());
        dto.setAlreadyApplied(alreadyApplied);
        dto.setStudentDepartment(student.getDepartment());
        dto.setStudentSemester(student.getSemester());
        dto.setStudentComputedCgpa(snapshot.computedCgpa());
        dto.setStudentActiveBacklogs(snapshot.activeBacklogs());
        dto.setReasons(eval.reasons());
        dto.setSummaryMessage(eval.summary());
        return dto;
    }

    @Transactional
    public PlacementDriveDto createDrive(PlacementDriveDto dto) {
        return createDrive(dto, null);
    }

    @Transactional
    public PlacementDriveDto createDrive(PlacementDriveDto dto, Authentication authentication) {
        validateDriveDates(dto.getApplicationDeadline(), dto.getDriveDate());
        enforceDriveDtoAdminScope(dto, authentication, "create placement drive");
        PlacementCompany company = findCompany(dto.getCompanyId());

        PlacementDrive entity = new PlacementDrive();
        applyDriveFields(dto, entity, company, authentication);
        PlacementDrive saved = driveRepository.save(entity);

        int notified = 0;
        if (saved.getStatus() == DriveStatus.OPEN && !LocalDate.now().isAfter(saved.getApplicationDeadline())) {
            notified = dispatchEligibleNotifications(saved, authentication);
        }

        PlacementDriveDto response = toDriveDto(saved, 0L);
        response.setNotifiedStudentCount(notified);
        return response;
    }

    @Transactional
    public PlacementDriveDto updateDrive(Long id, PlacementDriveDto dto) {
        return updateDrive(id, dto, null);
    }

    @Transactional
    public PlacementDriveDto updateDrive(Long id, PlacementDriveDto dto, Authentication authentication) {
        validateId(id, "Drive id");
        PlacementDrive existing = driveRepository.findWithCompanyById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        enforceDriveAdminScope(existing, authentication, "update placement drive");
        enforceDriveDtoAdminScope(dto, authentication, "update placement drive");

        validateDriveDates(dto.getApplicationDeadline(), dto.getDriveDate());
        PlacementCompany company = findCompany(dto.getCompanyId());
        DriveStatus previousStatus = existing.getStatus();

        applyDriveFields(dto, existing, company, authentication);
        PlacementDrive saved = driveRepository.save(existing);

        int notified = 0;
        if (previousStatus != DriveStatus.OPEN
                && saved.getStatus() == DriveStatus.OPEN
                && !LocalDate.now().isAfter(saved.getApplicationDeadline())) {
            notified = dispatchEligibleNotifications(saved, authentication);
        }

        long count = applicationRepository.findByPlacementDriveIdOrderByApplicationDateDescIdDesc(id).size();
        PlacementDriveDto response = toDriveDto(saved, count);
        response.setNotifiedStudentCount(notified);
        return response;
    }

    @Transactional
    public PlacementDriveDto uploadDriveJobDescription(Long driveId, MultipartFile file, Authentication authentication) {
        validateId(driveId, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));
        enforceDriveAdminScope(drive, authentication, "upload job description");

        StoredFileMetadata stored = fileStorageService.storeJobDescription(file);
        String oldPath = drive.getJdStoredPath();
        drive.setJdFileName(stored.originalFileName());
        drive.setJdStoredPath(stored.storedRelativePath());
        drive.setJdContentType(stored.contentType());
        drive.setJdFileSize(stored.fileSize());
        PlacementDrive saved = driveRepository.save(drive);

        if (oldPath != null && !oldPath.equals(stored.storedRelativePath())) {
            fileStorageService.deleteQuietly(oldPath);
        }

        long count = applicationRepository.findByPlacementDriveIdOrderByApplicationDateDescIdDesc(driveId).size();
        return toDriveDto(saved, count);
    }

    public DownloadedDocument downloadDriveJobDescription(Long driveId, Authentication authentication) {
        validateId(driveId, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));
        enforceDriveAdminScope(drive, authentication, "download job description");

        if (drive.getJdStoredPath() == null || drive.getJdStoredPath().isBlank()) {
            throw new ResourceNotFoundException("No job description document uploaded for this placement drive");
        }
        byte[] content = fileStorageService.loadDocumentBytes(drive.getJdStoredPath());
        String filename = drive.getJdFileName() != null ? drive.getJdFileName() : ("drive-" + driveId + "-jd.pdf");
        String contentType = drive.getJdContentType() != null ? drive.getJdContentType() : "application/octet-stream";
        return new DownloadedDocument(filename, contentType, content);
    }

    @Transactional
    public int notifyEligibleStudents(Long driveId, Authentication authentication) {
        validateId(driveId, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));
        enforceDriveAdminScope(drive, authentication, "notify eligible students");
        if (drive.getStatus() != DriveStatus.OPEN) {
            throw new BadRequestException("Notifications can only be sent for OPEN placement drives");
        }
        if (LocalDate.now().isAfter(drive.getApplicationDeadline())) {
            throw new BadRequestException("Cannot notify students after the application deadline has passed");
        }
        return dispatchEligibleNotifications(drive, authentication);
    }

    @Transactional
    public void deleteDrive(Long id) {
        deleteDrive(id, null);
    }

    @Transactional
    public void deleteDrive(Long id, Authentication authentication) {
        validateId(id, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        enforceDriveAdminScope(drive, authentication, "delete placement drive");

        if (applicationRepository.existsByPlacementDriveId(id)) {
            throw new ConflictException("Cannot delete placement drive with existing student applications");
        }
        if (driveRequirementRepository.existsByPlacementDriveId(id)) {
            throw new ConflictException("Cannot delete placement drive with existing skill requirements");
        }
        String jdPath = drive.getJdStoredPath();
        driveRepository.deleteById(id);
        fileStorageService.deleteQuietly(jdPath);
    }

    // ---- Applications & Resume Management ----

    public List<PlacementApplicationDto> getApplications(Authentication authentication, Long driveIdFilter) {
        return getApplications(authentication, driveIdFilter, null, null);
    }

    public List<PlacementApplicationDto> getApplications(
            Authentication authentication,
            Long driveIdFilter,
            ApplicationStatus statusFilter,
            String departmentFilter) {
        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            return applicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(ownStudent.getId())
                    .stream()
                    .filter(app -> driveIdFilter == null || driveIdFilter.equals(app.getPlacementDrive().getId()))
                    .filter(app -> statusFilter == null || statusFilter == app.getStatus())
                    .map(this::toApplicationDto)
                    .toList();
        }

        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        String normalizedDeptFilter = normalizeOptional(departmentFilter);
        if (restrictedDept.isPresent()
                && normalizedDeptFilter != null
                && !restrictedDept.get().equalsIgnoreCase(normalizedDeptFilter)) {
            throw new AccessDeniedException("Department Administrator can filter applications only within " + restrictedDept.get());
        }

        List<PlacementApplication> list;
        if (driveIdFilter != null) {
            validateId(driveIdFilter, "Drive id");
            PlacementDrive drive = driveRepository.findWithCompanyById(driveIdFilter)
                    .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveIdFilter));
            enforceDriveAdminScope(drive, authentication, "view drive applications");
            list = applicationRepository.findByPlacementDriveIdOrderByApplicationDateDescIdDesc(driveIdFilter);
        } else {
            list = applicationRepository.findAllByOrderByApplicationDateDescIdDesc();
        }

        return list.stream()
                .filter(app -> AdminScopeHelper.matchesDepartment(app.getStudent().getDepartment(), restrictedDept))
                .filter(app -> statusFilter == null || statusFilter == app.getStatus())
                .filter(app -> normalizedDeptFilter == null
                        || (app.getStudent().getDepartment() != null
                        && app.getStudent().getDepartment().trim().equalsIgnoreCase(normalizedDeptFilter)))
                .map(this::toApplicationDto)
                .toList();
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
        } else {
            AdminScopeHelper.requireDepartmentAccess(
                    app.getStudent().getDepartment(), authentication, userRepository, "view placement application");
        }
        return toApplicationDto(app);
    }

    @Transactional
    public PlacementApplicationDto applyToDrive(PlacementApplicationDto dto, Authentication authentication) {
        return createApplicationInternal(dto.getDriveId(), dto.getStudentId(), dto.getCgpa(), dto.getActiveBacklogs(), null, authentication);
    }

    @Transactional
    public PlacementApplicationDto applyToDriveWithResume(
            Long driveId,
            Double cgpa,
            Integer activeBacklogs,
            MultipartFile resumeFile,
            Authentication authentication) {
        if (resumeFile == null || resumeFile.isEmpty()) {
            throw new BadRequestException("Resume upload (PDF or DOCX) is required to apply");
        }
        return createApplicationInternal(driveId, null, cgpa, activeBacklogs, resumeFile, authentication);
    }

    public DownloadedDocument downloadApplicationResume(Long applicationId, Authentication authentication) {
        validateId(applicationId, "Application id");
        PlacementApplication app = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement application not found with id: " + applicationId));

        if (hasRole(authentication, "ROLE_STUDENT")) {
            Student ownStudent = resolveAuthenticatedStudent(authentication);
            if (!app.getStudent().getId().equals(ownStudent.getId())) {
                throw new AccessDeniedException("Students can download only their own uploaded resumes");
            }
        } else if (AdminScopeHelper.isAdmin(authentication)) {
            AdminScopeHelper.requireDepartmentAccess(
                    app.getStudent().getDepartment(), authentication, userRepository, "download applicant resume");
        } else {
            throw new AccessDeniedException("Access denied to applicant resume");
        }

        if (app.getResumeStoredPath() == null || app.getResumeStoredPath().isBlank()) {
            throw new ResourceNotFoundException("No resume uploaded for this placement application");
        }
        byte[] content = fileStorageService.loadDocumentBytes(app.getResumeStoredPath());
        String filename = app.getResumeFileName() != null
                ? app.getResumeFileName()
                : ("application-" + applicationId + "-resume.pdf");
        String contentType = app.getResumeContentType() != null
                ? app.getResumeContentType()
                : "application/octet-stream";
        return new DownloadedDocument(filename, contentType, content);
    }

    public ExportedWorkbook exportDriveApplicantsExcel(
            Long driveId,
            ApplicationStatus statusFilter,
            String departmentFilter,
            Authentication authentication) {
        validateId(driveId, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));
        enforceDriveAdminScope(drive, authentication, "export drive applicants");

        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        String normalizedDeptFilter = normalizeOptional(departmentFilter);
        if (restrictedDept.isPresent()
                && normalizedDeptFilter != null
                && !restrictedDept.get().equalsIgnoreCase(normalizedDeptFilter)) {
            throw new AccessDeniedException("Department Administrator can export applicants only within " + restrictedDept.get());
        }

        List<PlacementApplication> applicants = applicationRepository
                .findByPlacementDriveIdOrderByApplicationDateDescIdDesc(driveId)
                .stream()
                .filter(app -> AdminScopeHelper.matchesDepartment(app.getStudent().getDepartment(), restrictedDept))
                .filter(app -> statusFilter == null || statusFilter == app.getStatus())
                .filter(app -> normalizedDeptFilter == null
                        || (app.getStudent().getDepartment() != null
                        && app.getStudent().getDepartment().trim().equalsIgnoreCase(normalizedDeptFilter)))
                .toList();

        byte[] workbookBytes = excelExportService.exportDriveApplicants(drive, applicants);
        String safeCompany = drive.getCompany().getCompanyName().replaceAll("[^A-Za-z0-9_-]", "_");
        String filename = "drive-" + driveId + "-" + safeCompany + "-applicants.xlsx";
        return new ExportedWorkbook(filename, workbookBytes);
    }

    @Transactional
    public PlacementApplicationDto updateApplicationStatus(Long id, ApplicationStatusUpdateDto dto) {
        return updateApplicationStatus(id, dto, null);
    }

    @Transactional
    public PlacementApplicationDto updateApplicationStatus(
            Long id,
            ApplicationStatusUpdateDto dto,
            Authentication authentication) {
        validateId(id, "Application id");
        PlacementApplication app = applicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement application not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(
                app.getStudent().getDepartment(), authentication, userRepository, "update application status");
        app.setStatus(dto.getStatus());
        return toApplicationDto(applicationRepository.save(app));
    }

    @Transactional
    public void deleteApplication(Long id) {
        deleteApplication(id, null);
    }

    @Transactional
    public void deleteApplication(Long id, Authentication authentication) {
        validateId(id, "Application id");
        PlacementApplication app = applicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement application not found with id: " + id));
        AdminScopeHelper.requireDepartmentAccess(
                app.getStudent().getDepartment(), authentication, userRepository, "delete placement application");
        String resumePath = app.getResumeStoredPath();
        applicationRepository.deleteById(id);
        fileStorageService.deleteQuietly(resumePath);
    }

    // ---- Internal Core Workflows & Eligibility Logic ----

    private PlacementApplicationDto createApplicationInternal(
            Long driveId,
            Long requestedStudentId,
            Double providedCgpa,
            Integer providedBacklogs,
            MultipartFile resumeFile,
            Authentication authentication) {
        validateId(driveId, "Drive id");
        PlacementDrive drive = driveRepository.findWithCompanyById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));

        Student student;
        if (hasRole(authentication, "ROLE_STUDENT")) {
            student = resolveAuthenticatedStudent(authentication);
            if (requestedStudentId != null && !requestedStudentId.equals(student.getId())) {
                throw new AccessDeniedException("Students can apply only for themselves");
            }
        } else {
            validateId(requestedStudentId, "Student id");
            student = studentRepository.findById(requestedStudentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + requestedStudentId));
            AdminScopeHelper.requireDepartmentAccess(
                    student.getDepartment(), authentication, userRepository, "submit placement application");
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
                            + formatEligibleDepartments(drive) + ")");
        }

        if (!isSemesterEligible(student, drive)) {
            throw new BadRequestException(
                    "Eligible semester requirement not met (required: " + formatEligibleSemesters(drive) + ")");
        }

        AcademicProfileSnapshot snapshot = computeAcademicSnapshot(student);
        int effectiveBacklogs = Math.max(
                snapshot.activeBacklogs(),
                providedBacklogs != null ? Math.max(0, providedBacklogs) : 0);
        int maxAllowedBacklogs = drive.getMaxBacklogs() != null ? drive.getMaxBacklogs() : 0;
        if (effectiveBacklogs > maxAllowedBacklogs) {
            throw new BadRequestException(
                    "Active backlogs (" + effectiveBacklogs + ") exceed maximum allowed (" + maxAllowedBacklogs + ")");
        }

        double effectiveCgpa = resolveEffectiveCgpa(providedCgpa, snapshot);
        if (effectiveCgpa < drive.getMinimumCgpa()) {
            throw new BadRequestException(
                    "Minimum required CGPA is " + drive.getMinimumCgpa() + " (provided: " + effectiveCgpa + ")");
        }

        if (applicationRepository.existsByStudentIdAndPlacementDriveId(student.getId(), drive.getId())) {
            throw new ConflictException("You have already applied to this placement drive");
        }

        StoredFileMetadata resumeMetadata = null;
        if (resumeFile != null && !resumeFile.isEmpty()) {
            resumeMetadata = fileStorageService.storeResume(resumeFile);
        }

        PlacementApplication application = new PlacementApplication();
        application.setStudent(student);
        application.setPlacementDrive(drive);
        application.setApplicationDate(today);
        application.setStudentCgpa(effectiveCgpa);
        application.setActiveBacklogs(effectiveBacklogs);
        application.setStatus(ApplicationStatus.APPLIED);
        if (resumeMetadata != null) {
            application.setResumeFileName(resumeMetadata.originalFileName());
            application.setResumeStoredPath(resumeMetadata.storedRelativePath());
            application.setResumeContentType(resumeMetadata.contentType());
            application.setResumeFileSize(resumeMetadata.fileSize());
        }

        try {
            return toApplicationDto(applicationRepository.save(application));
        } catch (RuntimeException ex) {
            if (resumeMetadata != null) {
                fileStorageService.deleteQuietly(resumeMetadata.storedRelativePath());
            }
            throw ex;
        }
    }

    private int dispatchEligibleNotifications(PlacementDrive drive, Authentication authentication) {
        LocalDate today = LocalDate.now();
        String sender = authentication != null && authentication.getName() != null
                ? authentication.getName()
                : "admin";
        List<Student> allStudents = studentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
        List<Notification> toSave = new ArrayList<>();

        for (Student student : allStudents) {
            AcademicProfileSnapshot snapshot = computeAcademicSnapshot(student);
            if (!isStudentAcademicallyEligibleForNotification(drive, student, snapshot)) {
                continue;
            }
            Notification notification = new Notification();
            notification.setTitle("Placement Opportunity: " + drive.getCompany().getCompanyName() + " — " + drive.getJobRole());
            StringBuilder msg = new StringBuilder();
            msg.append("You are eligible to apply for ").append(drive.getJobRole())
                    .append(" at ").append(drive.getCompany().getCompanyName()).append(". ");
            if (drive.getPackageOffered() != null && !drive.getPackageOffered().isBlank()) {
                msg.append("Package: ").append(drive.getPackageOffered()).append(". ");
            }
            if (drive.getJobLocation() != null && !drive.getJobLocation().isBlank()) {
                msg.append("Location: ").append(drive.getJobLocation()).append(". ");
            }
            msg.append("Minimum CGPA: ").append(drive.getMinimumCgpa())
                    .append(", Max Backlogs: ").append(drive.getMaxBacklogs() != null ? drive.getMaxBacklogs() : 0)
                    .append(". Apply before ").append(drive.getApplicationDeadline()).append(".");
            notification.setMessage(msg.toString());
            notification.setTargetRole(NotificationTargetRole.STUDENT);
            notification.setDepartment(student.getDepartment());
            notification.setRecipientStudent(student);
            notification.setCreatedDate(today);
            notification.setExpiryDate(drive.getApplicationDeadline());
            notification.setCreatedBy(sender);
            toSave.add(notification);
        }

        if (!toSave.isEmpty()) {
            notificationRepository.saveAll(toSave);
        }
        return toSave.size();
    }

    private boolean isStudentAcademicallyEligibleForNotification(
            PlacementDrive drive,
            Student student,
            AcademicProfileSnapshot snapshot) {
        if (drive.getStatus() != DriveStatus.OPEN) {
            return false;
        }
        if (LocalDate.now().isAfter(drive.getApplicationDeadline())) {
            return false;
        }
        if (!isDepartmentEligible(student, drive) || !isSemesterEligible(student, drive)) {
            return false;
        }
        int maxBacklogs = drive.getMaxBacklogs() != null ? drive.getMaxBacklogs() : 0;
        if (snapshot.activeBacklogs() > maxBacklogs) {
            return false;
        }
        if (drive.getMinimumCgpa() != null && drive.getMinimumCgpa() > 0.0) {
            if (snapshot.computedCgpa() == null || snapshot.computedCgpa() < drive.getMinimumCgpa()) {
                return false;
            }
        }
        return true;
    }

    private EligibilityEvaluation evaluateEligibility(
            PlacementDrive drive,
            Student student,
            AcademicProfileSnapshot snapshot,
            Double overrideCgpa,
            Integer overrideBacklogs,
            boolean alreadyApplied) {
        List<String> reasons = new ArrayList<>();
        LocalDate today = LocalDate.now();

        if (alreadyApplied) {
            reasons.add("Already applied to this drive");
        }
        if (drive.getStatus() != DriveStatus.OPEN) {
            reasons.add("Drive status is " + drive.getStatus());
        }
        if (today.isAfter(drive.getApplicationDeadline())) {
            reasons.add("Application deadline (" + drive.getApplicationDeadline() + ") has passed");
        }
        if (!isDepartmentEligible(student, drive)) {
            reasons.add("Department '" + student.getDepartment() + "' does not match required (" + formatEligibleDepartments(drive) + ")");
        }
        if (!isSemesterEligible(student, drive)) {
            reasons.add("Semester " + student.getSemester() + " does not meet requirement (" + formatEligibleSemesters(drive) + ")");
        }

        int effectiveBacklogs = Math.max(snapshot.activeBacklogs(), overrideBacklogs != null ? overrideBacklogs : 0);
        int maxAllowed = drive.getMaxBacklogs() != null ? drive.getMaxBacklogs() : 0;
        if (effectiveBacklogs > maxAllowed) {
            reasons.add("Active backlogs (" + effectiveBacklogs + ") exceed limit (" + maxAllowed + ")");
        }

        Double cgpaToCheck = overrideCgpa != null ? overrideCgpa : snapshot.computedCgpa();
        if (drive.getMinimumCgpa() != null && drive.getMinimumCgpa() > 0.0) {
            if (cgpaToCheck == null) {
                reasons.add("Minimum CGPA is " + drive.getMinimumCgpa() + " (enter verified CGPA when applying or record exam results)");
            } else if (cgpaToCheck < drive.getMinimumCgpa()) {
                reasons.add("Academic CGPA " + cgpaToCheck + " is below required " + drive.getMinimumCgpa());
            }
        }

        boolean eligible = reasons.isEmpty();
        String summary = eligible ? "Eligible to apply" : String.join("; ", reasons);
        return new EligibilityEvaluation(eligible, reasons, summary);
    }

    private AcademicProfileSnapshot computeAcademicSnapshot(Student student) {
        List<ExamResult> results = examResultRepository
                .findByStudentIdOrderByExaminationExamDateDescIdDesc(student.getId());
        if (results == null || results.isEmpty()) {
            return new AcademicProfileSnapshot(null, 0);
        }
        double avgPercent = results.stream()
                .mapToDouble(ExamResult::getPercentage)
                .average()
                .orElse(0.0);
        double computedCgpa = Math.round((avgPercent / 10.0) * 100.0) / 100.0;
        int failedCount = (int) results.stream()
                .filter(r -> r.getResultStatus() == ResultStatus.FAIL)
                .count();
        return new AcademicProfileSnapshot(computedCgpa, failedCount);
    }

    private double resolveEffectiveCgpa(Double providedCgpa, AcademicProfileSnapshot snapshot) {
        if (providedCgpa != null) {
            if (providedCgpa < 0.0 || providedCgpa > 10.0) {
                throw new BadRequestException("CGPA must be between 0.0 and 10.0");
            }
            return Math.round(providedCgpa * 100.0) / 100.0;
        }
        if (snapshot.computedCgpa() == null) {
            throw new BadRequestException("Please provide your current CGPA (0.0 - 10.0) to apply");
        }
        return snapshot.computedCgpa();
    }

    private boolean isDepartmentEligible(Student student, PlacementDrive drive) {
        Set<String> allowed = parseDepartmentTokens(drive);
        if (allowed.isEmpty() || allowed.contains("all")) {
            return true;
        }
        return student.getDepartment() != null
                && allowed.contains(student.getDepartment().trim().toLowerCase());
    }

    private boolean isSemesterEligible(Student student, PlacementDrive drive) {
        if (student.getSemester() == null) {
            return false;
        }
        String semList = normalizeOptional(drive.getEligibleSemesters());
        if (semList != null) {
            for (String token : semList.split(",")) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty()) {
                    try {
                        if (Integer.parseInt(trimmed) == student.getSemester()) {
                            return true;
                        }
                    } catch (NumberFormatException ignored) {
                        // Ignore invalid token
                    }
                }
            }
        }
        return drive.getEligibleSemester() != null && student.getSemester() >= drive.getEligibleSemester();
    }

    private Set<String> parseDepartmentTokens(PlacementDrive drive) {
        Set<String> tokens = new LinkedHashSet<>();
        String multi = normalizeOptional(drive.getEligibleDepartments());
        if (multi != null) {
            for (String part : multi.split(",")) {
                String trimmed = part.trim().toLowerCase();
                if (!trimmed.isEmpty()) {
                    tokens.add(trimmed);
                }
            }
        }
        String single = normalizeOptional(drive.getEligibleDepartment());
        if (single != null && tokens.isEmpty()) {
            tokens.add(single.toLowerCase());
        }
        return tokens;
    }

    private String formatEligibleDepartments(PlacementDrive drive) {
        String multi = normalizeOptional(drive.getEligibleDepartments());
        return multi != null ? multi : drive.getEligibleDepartment();
    }

    private String formatEligibleSemesters(PlacementDrive drive) {
        String multi = normalizeOptional(drive.getEligibleSemesters());
        return multi != null ? ("Semesters " + multi) : ("Semester " + drive.getEligibleSemester() + "+");
    }

    // ---- Role & Department Isolation Helpers ----

    private void enforceCompanyAdminScope(Long companyId, Authentication authentication, String action) {
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        if (restrictedDept.isEmpty()) {
            return;
        }
        List<PlacementDrive> drives = driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc().stream()
                .filter(d -> d.getCompany().getId().equals(companyId))
                .toList();
        boolean hasOtherDeptDrive = drives.stream()
                .anyMatch(d -> !isDriveStrictlyScopedToDepartment(d, restrictedDept.get()));
        if (hasOtherDeptDrive) {
            throw new AccessDeniedException(
                    "Department Administrator cannot " + action + " when drives involve other departments");
        }
    }

    private void enforceDriveAdminScope(PlacementDrive drive, Authentication authentication, String action) {
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        if (restrictedDept.isEmpty()) {
            return;
        }
        if (!isDriveAccessibleToDepartmentAdmin(drive, restrictedDept.get())) {
            throw new AccessDeniedException(
                    "Department Administrator (" + restrictedDept.get() + ") cannot " + action + " for another department");
        }
    }

    private void enforceDriveDtoAdminScope(PlacementDriveDto dto, Authentication authentication, String action) {
        Optional<String> restrictedDept = AdminScopeHelper.resolveRestrictedAdminDepartment(authentication, userRepository);
        if (restrictedDept.isEmpty()) {
            return;
        }
        String hodDept = restrictedDept.get().trim();
        String deptInput = normalizeOptional(dto.getEligibleDepartments());
        String single = normalizeOptional(dto.getEligibleDepartment());
        String effective = deptInput != null ? deptInput : single;
        if (effective == null || "ALL".equalsIgnoreCase(effective)
                || effective.contains(",")
                || !effective.equalsIgnoreCase(hodDept)) {
            throw new AccessDeniedException(
                    "Department Administrator can " + action + " only for assigned department (" + hodDept + ")");
        }
        dto.setEligibleDepartment(hodDept);
        dto.setEligibleDepartments(hodDept);
    }

    private boolean isDriveAccessibleToDepartmentAdmin(PlacementDrive drive, String hodDepartment) {
        Set<String> tokens = parseDepartmentTokens(drive);
        return tokens.contains("all") || tokens.contains(hodDepartment.trim().toLowerCase());
    }

    private boolean isDriveStrictlyScopedToDepartment(PlacementDrive drive, String hodDepartment) {
        Set<String> tokens = parseDepartmentTokens(drive);
        return tokens.size() == 1 && tokens.contains(hodDepartment.trim().toLowerCase());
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
        target.setLogoUrl(normalizeOptional(dto.getLogoUrl()));
    }

    private void applyDriveFields(
            PlacementDriveDto dto,
            PlacementDrive target,
            PlacementCompany company,
            Authentication authentication) {
        target.setCompany(company);
        target.setJobRole(normalizeRequired(dto.getJobRole()));
        target.setJobDescription(normalizeOptional(dto.getJobDescription()));
        target.setRequiredSkills(normalizeOptional(dto.getRequiredSkills()));
        target.setSoftSkills(normalizeOptional(dto.getSoftSkills()));
        target.setEligibilityCriteria(normalizeRequired(dto.getEligibilityCriteria()));
        target.setMinimumCgpa(Math.round(dto.getMinimumCgpa() * 100.0) / 100.0);
        target.setMaxBacklogs(dto.getMaxBacklogs() != null ? Math.max(0, dto.getMaxBacklogs()) : 0);
        target.setPackageOffered(normalizeOptional(dto.getPackageOffered()));
        target.setJobLocation(normalizeOptional(dto.getJobLocation()));
        target.setJobType(normalizeOptional(dto.getJobType()));
        target.setOpenings(dto.getOpenings());

        String multiDepts = normalizeOptional(dto.getEligibleDepartments());
        String singleDept = normalizeRequired(dto.getEligibleDepartment());
        target.setEligibleDepartment(singleDept);
        target.setEligibleDepartments(multiDepts != null ? multiDepts : singleDept);

        target.setEligibleSemester(dto.getEligibleSemester());
        target.setEligibleSemesters(normalizeOptional(dto.getEligibleSemesters()));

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
        dto.setLogoUrl(company.getLogoUrl());
        return dto;
    }

    private PlacementDriveDto toDriveDto(PlacementDrive drive, long applicantCount) {
        PlacementDriveDto dto = new PlacementDriveDto();
        dto.setId(drive.getId());
        dto.setCompanyId(drive.getCompany().getId());
        dto.setCompanyName(drive.getCompany().getCompanyName());
        dto.setCompanyLocation(drive.getCompany().getLocation());
        dto.setCompanyWebsite(drive.getCompany().getWebsite());
        dto.setCompanyDescription(drive.getCompany().getDescription());
        dto.setCompanyLogoUrl(drive.getCompany().getLogoUrl());
        dto.setJobRole(drive.getJobRole());
        dto.setJobDescription(drive.getJobDescription());
        dto.setRequiredSkills(drive.getRequiredSkills());
        dto.setSoftSkills(drive.getSoftSkills());
        dto.setEligibilityCriteria(drive.getEligibilityCriteria());
        dto.setMinimumCgpa(drive.getMinimumCgpa());
        dto.setMaxBacklogs(drive.getMaxBacklogs());
        dto.setPackageOffered(drive.getPackageOffered());
        dto.setJobLocation(drive.getJobLocation());
        dto.setJobType(drive.getJobType());
        dto.setOpenings(drive.getOpenings());
        dto.setEligibleDepartment(drive.getEligibleDepartment());
        dto.setEligibleDepartments(drive.getEligibleDepartments() != null ? drive.getEligibleDepartments() : drive.getEligibleDepartment());
        dto.setEligibleSemester(drive.getEligibleSemester());
        dto.setEligibleSemesters(drive.getEligibleSemesters());
        dto.setApplicationDeadline(drive.getApplicationDeadline());
        dto.setDriveDate(drive.getDriveDate());
        dto.setStatus(drive.getStatus());
        dto.setJdFileName(drive.getJdFileName());
        dto.setJdContentType(drive.getJdContentType());
        dto.setJdFileSize(drive.getJdFileSize());
        dto.setHasJdDocument(drive.getJdStoredPath() != null && !drive.getJdStoredPath().isBlank());
        dto.setApplicantCount(applicantCount);
        return dto;
    }

    private PlacementApplicationDto toApplicationDto(PlacementApplication app) {
        PlacementApplicationDto dto = new PlacementApplicationDto();
        dto.setId(app.getId());
        dto.setStudentId(app.getStudent().getId());
        dto.setStudentName(app.getStudent().getName());
        dto.setStudentRollNumber(app.getStudent().getRollNumber());
        dto.setStudentEmail(app.getStudent().getEmail());
        dto.setStudentPhone(app.getStudent().getPhone());
        dto.setStudentDepartment(app.getStudent().getDepartment());
        dto.setStudentSemester(app.getStudent().getSemester());
        dto.setDriveId(app.getPlacementDrive().getId());
        dto.setCompanyId(app.getPlacementDrive().getCompany().getId());
        dto.setCompanyName(app.getPlacementDrive().getCompany().getCompanyName());
        dto.setJobRole(app.getPlacementDrive().getJobRole());
        dto.setPackageOffered(app.getPlacementDrive().getPackageOffered());
        dto.setJobLocation(app.getPlacementDrive().getJobLocation());
        dto.setDriveDate(app.getPlacementDrive().getDriveDate());
        dto.setApplicationDate(app.getApplicationDate());
        dto.setCgpa(app.getStudentCgpa());
        dto.setActiveBacklogs(app.getActiveBacklogs());
        dto.setStatus(app.getStatus());
        dto.setResumeFileName(app.getResumeFileName());
        dto.setResumeContentType(app.getResumeContentType());
        dto.setResumeFileSize(app.getResumeFileSize());
        dto.setHasResume(app.getResumeStoredPath() != null && !app.getResumeStoredPath().isBlank());
        dto.setEligibilitySummary(app.getPlacementDrive().getEligibilityCriteria());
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

    private record AcademicProfileSnapshot(Double computedCgpa, int activeBacklogs) {
    }

    private record EligibilityEvaluation(boolean eligible, List<String> reasons, String summary) {
    }

    public record DownloadedDocument(String fileName, String contentType, byte[] content) {
    }

    public record ExportedWorkbook(String fileName, byte[] content) {
    }
}
