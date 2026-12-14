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
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.DriveSkillRequirementRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.NotificationRepository;
import com.smartcampus.repository.PlacementApplicationRepository;
import com.smartcampus.repository.PlacementCompanyRepository;
import com.smartcampus.repository.PlacementDriveRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlacementServiceTest {

    @Mock
    private PlacementCompanyRepository companyRepository;

    @Mock
    private PlacementDriveRepository driveRepository;

    @Mock
    private PlacementApplicationRepository applicationRepository;

    @Mock
    private DriveSkillRequirementRepository driveRequirementRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private PlacementFileStorageService fileStorageService;

    @Mock
    private PlacementExcelExportService excelExportService;

    @InjectMocks
    private PlacementService placementService;

    @Test
    void createCompanyPreventsDuplicateCompanyName() {
        PlacementCompanyDto dto = new PlacementCompanyDto();
        dto.setCompanyName("Vertex Systems");
        dto.setLocation("Bengaluru");

        when(companyRepository.existsByCompanyNameIgnoreCase("Vertex Systems")).thenReturn(true);

        assertThatThrownBy(() -> placementService.createCompany(dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createDriveRejectsDriveDateBeforeDeadline() {
        PlacementDriveDto dto = new PlacementDriveDto();
        dto.setCompanyId(1L);
        dto.setJobRole("Backend Developer");
        dto.setEligibilityCriteria("No backlogs");
        dto.setMinimumCgpa(7.0);
        dto.setEligibleDepartment("Computer Science");
        dto.setEligibleSemester(6);
        dto.setApplicationDeadline(LocalDate.now().plusDays(10));
        dto.setDriveDate(LocalDate.now().plusDays(5));
        dto.setStatus(DriveStatus.OPEN);

        assertThatThrownBy(() -> placementService.createDrive(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Drive date cannot be before application deadline");
    }

    @Test
    void studentDrivesReturnsOnlyEligibleOpenNonExpiredDrivesWithAppliedFlag() {
        Student student = buildStudent(5L, "CS2024001", "student1@campus.edu", "Computer Science", 7);
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);

        PlacementCompany company = buildCompany(1L, "Vertex Systems", "Bengaluru");
        PlacementDrive eligibleOpen = buildDrive(
                10L, company, "Software Engineer", 7.0, "Computer Science", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);
        PlacementDrive expiredOpen = buildDrive(
                11L, company, "QA Engineer", 6.5, "Computer Science", 6,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(5), DriveStatus.OPEN);
        PlacementDrive wrongDept = buildDrive(
                12L, company, "Embedded Engineer", 6.5, "Electronics", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);
        PlacementDrive higherSem = buildDrive(
                13L, company, "Senior Intern", 6.5, "ALL", 8,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);
        PlacementDrive closedDrive = buildDrive(
                14L, company, "Data Analyst", 6.5, "ALL", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.CLOSED);

        PlacementApplication existingApp = new PlacementApplication();
        existingApp.setPlacementDrive(eligibleOpen);

        when(driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc())
                .thenReturn(List.of(eligibleOpen, expiredOpen, wrongDept, higherSem, closedDrive));
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(applicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(5L))
                .thenReturn(List.of(existingApp));

        List<PlacementDriveDto> visible = placementService.getDrives(auth("student1", "ROLE_STUDENT"));

        assertThat(visible).hasSize(1);
        assertThat(visible.get(0).getId()).isEqualTo(10L);
        assertThat(visible.get(0).isAlreadyApplied()).isTrue();
    }

    @Test
    void studentCanApplyToEligibleDriveUsingExamAverageCgpaWhenCgpaNotExplicit() {
        Student student = buildStudent(5L, "CS2024001", "student1@campus.edu", "Computer Science", 7);
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        PlacementCompany company = buildCompany(1L, "Vertex Systems", "Bengaluru");
        PlacementDrive drive = buildDrive(
                10L, company, "Software Engineer", 7.5, "Computer Science", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);

        ExamResult result = new ExamResult();
        result.setPercentage(82.0);

        PlacementApplicationDto request = new PlacementApplicationDto();
        request.setDriveId(10L);

        when(driveRepository.findWithCompanyById(10L)).thenReturn(Optional.of(drive));
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(5L))
                .thenReturn(List.of(result));
        when(applicationRepository.existsByStudentIdAndPlacementDriveId(5L, 10L)).thenReturn(false);
        when(applicationRepository.save(any(PlacementApplication.class))).thenAnswer(inv -> {
            PlacementApplication saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });

        PlacementApplicationDto savedDto = placementService.applyToDrive(request, auth("student1", "ROLE_STUDENT"));

        assertThat(savedDto.getId()).isEqualTo(100L);
        assertThat(savedDto.getCgpa()).isEqualTo(8.2);
        assertThat(savedDto.getStatus()).isEqualTo(ApplicationStatus.APPLIED);
    }

    @Test
    void applyToDriveRejectsDuplicateApplicationExpiredDeadlineAndLowCgpa() {
        Student student = buildStudent(5L, "CS2024001", "student1@campus.edu", "Computer Science", 7);
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        PlacementCompany company = buildCompany(1L, "Vertex Systems", "Bengaluru");

        PlacementDrive openDrive = buildDrive(
                10L, company, "Software Engineer", 8.0, "Computer Science", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));

        // Low CGPA
        PlacementApplicationDto lowCgpaReq = new PlacementApplicationDto();
        lowCgpaReq.setDriveId(10L);
        lowCgpaReq.setCgpa(7.2);
        when(driveRepository.findWithCompanyById(10L)).thenReturn(Optional.of(openDrive));

        assertThatThrownBy(() -> placementService.applyToDrive(lowCgpaReq, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Minimum required CGPA");

        // Duplicate application
        PlacementApplicationDto duplicateReq = new PlacementApplicationDto();
        duplicateReq.setDriveId(10L);
        duplicateReq.setCgpa(8.5);
        when(applicationRepository.existsByStudentIdAndPlacementDriveId(5L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> placementService.applyToDrive(duplicateReq, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already applied");

        // Expired deadline
        PlacementDrive expiredDrive = buildDrive(
                11L, company, "Data Engineer", 7.0, "Computer Science", 6,
                LocalDate.now().minusDays(2), LocalDate.now().plusDays(3), DriveStatus.OPEN);
        PlacementApplicationDto expiredReq = new PlacementApplicationDto();
        expiredReq.setDriveId(11L);
        expiredReq.setCgpa(8.5);
        when(driveRepository.findWithCompanyById(11L)).thenReturn(Optional.of(expiredDrive));

        assertThatThrownBy(() -> placementService.applyToDrive(expiredReq, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    void studentCannotViewAnotherStudentsApplication() {
        Student ownStudent = buildStudent(5L, "CS2024001", "student1@campus.edu", "Computer Science", 7);
        Student otherStudent = buildStudent(6L, "CS2024002", "student2@campus.edu", "Computer Science", 7);
        User studentUser = buildUser("student1", "student1@campus.edu", Role.STUDENT);
        PlacementCompany company = buildCompany(1L, "Vertex Systems", "Bengaluru");
        PlacementDrive drive = buildDrive(
                10L, company, "Software Engineer", 7.0, "Computer Science", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);

        PlacementApplication otherApp = new PlacementApplication();
        ReflectionTestUtils.setField(otherApp, "id", 55L);
        otherApp.setStudent(otherStudent);
        otherApp.setPlacementDrive(drive);
        otherApp.setApplicationDate(LocalDate.now());
        otherApp.setStatus(ApplicationStatus.APPLIED);

        when(applicationRepository.findWithDetailsById(55L)).thenReturn(Optional.of(otherApp));
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(ownStudent));

        assertThatThrownBy(() -> placementService.getApplicationById(55L, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("only their own placement applications");
    }

    @Test
    void adminCanUpdateApplicationStatus() {
        Student student = buildStudent(5L, "CS2024001", "student1@campus.edu", "Computer Science", 7);
        PlacementCompany company = buildCompany(1L, "Vertex Systems", "Bengaluru");
        PlacementDrive drive = buildDrive(
                10L, company, "Software Engineer", 7.0, "Computer Science", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);

        PlacementApplication app = new PlacementApplication();
        ReflectionTestUtils.setField(app, "id", 70L);
        app.setStudent(student);
        app.setPlacementDrive(drive);
        app.setApplicationDate(LocalDate.now());
        app.setStudentCgpa(8.5);
        app.setStatus(ApplicationStatus.APPLIED);

        ApplicationStatusUpdateDto statusDto = new ApplicationStatusUpdateDto();
        statusDto.setStatus(ApplicationStatus.SHORTLISTED);

        when(applicationRepository.findWithDetailsById(70L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(app)).thenReturn(app);

        PlacementApplicationDto updated = placementService.updateApplicationStatus(70L, statusDto);

        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.SHORTLISTED);
        verify(applicationRepository).save(app);
    }

    @Test
    void deleteDrivePreventsDeletionWhenSkillRequirementsExist() {
        PlacementCompany company = buildCompany(1L, "Vertex Systems", "Bengaluru");
        PlacementDrive drive = buildDrive(
                10L, company, "Software Engineer", 7.0, "Computer Science", 6,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(10), DriveStatus.OPEN);
        when(driveRepository.findWithCompanyById(10L)).thenReturn(Optional.of(drive));
        when(applicationRepository.existsByPlacementDriveId(10L)).thenReturn(false);
        when(driveRequirementRepository.existsByPlacementDriveId(10L)).thenReturn(true);

        assertThatThrownBy(() -> placementService.deleteDrive(10L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("skill requirements");
    }

    private Authentication auth(String username, String role) {
        return new UsernamePasswordAuthenticationToken(
                username, "password", List.of(new SimpleGrantedAuthority(role)));
    }

    private User buildUser(String username, String email, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setRole(role);
        user.setFullName(username);
        return user;
    }

    private Student buildStudent(Long id, String roll, String email, String dept, int semester) {
        Student student = new Student();
        ReflectionTestUtils.setField(student, "id", id);
        student.setRollNumber(roll);
        student.setName("Student " + roll);
        student.setEmail(email);
        student.setDepartment(dept);
        student.setSemester(semester);
        return student;
    }

    private PlacementCompany buildCompany(Long id, String name, String location) {
        PlacementCompany company = new PlacementCompany();
        ReflectionTestUtils.setField(company, "id", id);
        company.setCompanyName(name);
        company.setLocation(location);
        return company;
    }

    private PlacementDrive buildDrive(
            Long id,
            PlacementCompany company,
            String role,
            double minCgpa,
            String dept,
            int sem,
            LocalDate deadline,
            LocalDate driveDate,
            DriveStatus status) {
        PlacementDrive drive = new PlacementDrive();
        ReflectionTestUtils.setField(drive, "id", id);
        drive.setCompany(company);
        drive.setJobRole(role);
        drive.setEligibilityCriteria("Clear all core subjects");
        drive.setMinimumCgpa(minCgpa);
        drive.setEligibleDepartment(dept);
        drive.setEligibleSemester(sem);
        drive.setApplicationDeadline(deadline);
        drive.setDriveDate(driveDate);
        drive.setStatus(status);
        return drive;
    }
}
