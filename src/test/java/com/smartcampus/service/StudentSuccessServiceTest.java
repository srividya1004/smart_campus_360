package com.smartcampus.service;

import com.smartcampus.dto.ReadinessCategoryDto;
import com.smartcampus.dto.RecoveryRecommendationDto;
import com.smartcampus.dto.StudentSuccessOverviewDto;
import com.smartcampus.entity.AcademicRiskLevel;
import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.LeaveApplicantRole;
import com.smartcampus.entity.LeaveApplication;
import com.smartcampus.entity.LeaveStatus;
import com.smartcampus.entity.PlacementApplication;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.LeaveApplicationRepository;
import com.smartcampus.repository.PlacementApplicationRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentSuccessServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private PlacementApplicationRepository placementApplicationRepository;

    @Mock
    private LeaveApplicationRepository leaveApplicationRepository;

    @InjectMocks
    private StudentSuccessService studentSuccessService;

    @Test
    void calculatesHighRiskCombinedRecoveryPlanAndTimelineWhenAttendanceAndMarksAreLow() {
        User user = buildUser(10L, "student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "Aarav Sharma", "student1@campus.edu", "Computer Science", 6);
        Faculty faculty = new Faculty();
        faculty.setName("Dr. Meera Nair");

        // 3 classes total, 1 PRESENT, 2 ABSENT => 33.33% attendance (< 65% => HIGH risk)
        List<Attendance> attendance = List.of(
                buildAttendance(LocalDate.now().minusDays(1), "Algorithms", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(2), "Algorithms", faculty, student, AttendanceStatus.ABSENT),
                buildAttendance(LocalDate.now().minusDays(3), "Operating Systems", faculty, student, AttendanceStatus.ABSENT)
        );

        // 1 failed exam at 35% (< 40% => HIGH risk)
        List<ExamResult> results = List.of(
                buildResult("Midterm", "Algorithms", LocalDate.now().minusDays(4), 35.0, 100.0, 40.0, 35.0, ResultStatus.FAIL)
        );

        PlacementCompany company = new PlacementCompany();
        company.setCompanyName("Vertex Systems");
        PlacementDrive drive = new PlacementDrive();
        drive.setCompany(company);
        drive.setJobRole("Intern");
        drive.setDriveDate(LocalDate.now().plusDays(15));
        PlacementApplication app = new PlacementApplication();
        app.setPlacementDrive(drive);
        app.setApplicationDate(LocalDate.now().minusDays(1));
        app.setStudentCgpa(7.5);
        app.setStatus(ApplicationStatus.APPLIED);

        LeaveApplication approvedLeave = new LeaveApplication();
        approvedLeave.setApplicantRole(LeaveApplicantRole.STUDENT);
        approvedLeave.setStartDate(LocalDate.now().plusDays(2));
        approvedLeave.setEndDate(LocalDate.now().plusDays(3));
        approvedLeave.setReason("Medical checkup");
        approvedLeave.setStatus(LeaveStatus.APPROVED);
        approvedLeave.setReviewDate(LocalDate.now());
        approvedLeave.setAdminRemarks("Approved");

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(5L)).thenReturn(attendance);
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(5L)).thenReturn(results);
        when(placementApplicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(5L)).thenReturn(List.of(app));
        when(leaveApplicationRepository.findByApplicantUserIdAndStatusInOrderByReviewDateDescIdDesc(
                10L, List.of(LeaveStatus.APPROVED, LeaveStatus.REJECTED)))
                .thenReturn(List.of(approvedLeave));

        StudentSuccessOverviewDto overview =
                studentSuccessService.getMySuccessDashboard(auth("student1", "ROLE_STUDENT"));

        assertThat(overview.getAttendancePercentage()).isEqualTo(33.33);
        assertThat(overview.getAverageMarksPercentage()).isEqualTo(35.0);
        assertThat(overview.getFailedExamCount()).isEqualTo(1);
        assertThat(overview.getRiskLevel()).isEqualTo(AcademicRiskLevel.HIGH);
        assertThat(overview.getRecommendations())
                .extracting(RecoveryRecommendationDto::getArea)
                .contains("Combined Academic Recovery Plan", "Attendance Recovery", "Examination & Subject Revision");
        assertThat(overview.getTimeline()).hasSize(6);
        assertThat(overview.getTimeline()).extracting("category")
                .contains("ATTENDANCE", "EXAMINATION", "PLACEMENT", "LEAVE");
    }

    @Test
    void calculatesMediumRiskWhenAttendanceOrMarksBetweenMediumAndLowThresholds() {
        User user = buildUser(10L, "student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "Aarav Sharma", "student1@campus.edu", "Computer Science", 6);
        Faculty faculty = new Faculty();
        faculty.setName("Dr. Meera Nair");

        // 4 classes, 3 PRESENT => 75.0% attendance (safe)
        List<Attendance> attendance = List.of(
                buildAttendance(LocalDate.now().minusDays(1), "Algorithms", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(2), "Algorithms", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(3), "Algorithms", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(4), "Algorithms", faculty, student, AttendanceStatus.ABSENT)
        );
        // 45% exam average (< 50% and >= 40% => MEDIUM risk)
        List<ExamResult> results = List.of(
                buildResult("Quiz", "Algorithms", LocalDate.now(), 45.0, 100.0, 40.0, 45.0, ResultStatus.PASS)
        );

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(5L)).thenReturn(attendance);
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(5L)).thenReturn(results);
        when(placementApplicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(5L)).thenReturn(List.of());
        when(leaveApplicationRepository.findByApplicantUserIdAndStatusInOrderByReviewDateDescIdDesc(
                10L, List.of(LeaveStatus.APPROVED, LeaveStatus.REJECTED))).thenReturn(List.of());

        StudentSuccessOverviewDto overview =
                studentSuccessService.getMySuccessDashboard(auth("student1", "ROLE_STUDENT"));

        assertThat(overview.getRiskLevel()).isEqualTo(AcademicRiskLevel.MEDIUM);
        assertThat(overview.isAttendanceAvailable()).isTrue();
        assertThat(overview.isMarksAvailable()).isTrue();
    }

    @Test
    void normalizesCampusReadinessScoreUsingOnlyAvailableCategories() {
        User user = buildUser(10L, "student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "Aarav Sharma", "student1@campus.edu", "Computer Science", 6);
        Faculty faculty = new Faculty();
        faculty.setName("Dr. Meera Nair");

        // 4/5 attended => 80% => Attendance 24.0 / 30.0
        List<Attendance> attendance = List.of(
                buildAttendance(LocalDate.now().minusDays(1), "Algorithms", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(2), "Algorithms", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(3), "Operating Systems", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(4), "Networks", faculty, student, AttendanceStatus.PRESENT),
                buildAttendance(LocalDate.now().minusDays(5), "Networks", faculty, student, AttendanceStatus.ABSENT)
        );
        // No exams (unavailable 40 pts), no placement apps (unavailable 20 pts)
        // Engagement: 3 distinct subjects * 2 = 6.0 / 10.0
        // Available possible = 30 + 10 = 40. Earned = 24 + 6 = 30 => Normalized = (30 / 40) * 100 = 75.0
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(5L)).thenReturn(attendance);
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(5L)).thenReturn(List.of());
        when(placementApplicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(5L)).thenReturn(List.of());
        when(leaveApplicationRepository.findByApplicantUserIdAndStatusInOrderByReviewDateDescIdDesc(
                10L, List.of(LeaveStatus.APPROVED, LeaveStatus.REJECTED))).thenReturn(List.of());

        StudentSuccessOverviewDto overview =
                studentSuccessService.getMySuccessDashboard(auth("student1", "ROLE_STUDENT"));

        assertThat(overview.getRiskLevel()).isEqualTo(AcademicRiskLevel.LOW);
        assertThat(overview.isMarksAvailable()).isFalse();
        assertThat(overview.getAverageMarksPercentage()).isNull();
        assertThat(overview.getReadinessScore().getRawPointsPossible()).isEqualTo(40.0);
        assertThat(overview.getReadinessScore().getRawPointsEarned()).isEqualTo(30.0);
        assertThat(overview.getReadinessScore().getNormalizedScore()).isEqualTo(75.0);
        assertThat(overview.getReadinessScore().getCategories())
                .filteredOn(c -> !c.isAvailable())
                .extracting(ReadinessCategoryDto::getName)
                .containsExactly("Academic Performance", "Placement Activity");
    }

    @Test
    void handlesCompletelyMissingDataSafelyWithoutInventingScores() {
        User user = buildUser(10L, "student1", "student1@campus.edu", Role.STUDENT);
        Student student = buildStudent(5L, "CS2024001", "Aarav Sharma", "student1@campus.edu", "Computer Science", 6);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(5L)).thenReturn(List.of());
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(5L)).thenReturn(List.of());
        when(placementApplicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(5L)).thenReturn(List.of());
        when(leaveApplicationRepository.findByApplicantUserIdAndStatusInOrderByReviewDateDescIdDesc(
                10L, List.of(LeaveStatus.APPROVED, LeaveStatus.REJECTED))).thenReturn(List.of());

        StudentSuccessOverviewDto overview =
                studentSuccessService.getMySuccessDashboard(auth("student1", "ROLE_STUDENT"));

        assertThat(overview.isAttendanceAvailable()).isFalse();
        assertThat(overview.isMarksAvailable()).isFalse();
        assertThat(overview.getAttendancePercentage()).isNull();
        assertThat(overview.getAverageMarksPercentage()).isNull();
        assertThat(overview.getReadinessScore().getNormalizedScore()).isNull();
        assertThat(overview.getTimeline()).isEmpty();
    }

    @Test
    void nonAdminCannotInspectArbitraryStudentDashboardById() {
        assertThatThrownBy(() ->
                studentSuccessService.getStudentSuccessDashboard(5L, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void resolvesStudentProfileViaExplicitUserIdLinkEvenWhenEmailAndRollDiffer() {
        User user = buildUser(3L, "student", "student@campus.local", Role.STUDENT);
        Student student = buildStudent(1L, "01", "Vidya", "personal@example.com", "CSBS", 7);

        when(userRepository.findByUsername("student")).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(3L)).thenReturn(Optional.of(student));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(1L)).thenReturn(List.of());
        when(examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(1L)).thenReturn(List.of());
        when(placementApplicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(1L)).thenReturn(List.of());
        when(leaveApplicationRepository.findByApplicantUserIdAndStatusInOrderByReviewDateDescIdDesc(
                3L, List.of(LeaveStatus.APPROVED, LeaveStatus.REJECTED))).thenReturn(List.of());

        StudentSuccessOverviewDto overview =
                studentSuccessService.getMySuccessDashboard(auth("student", "ROLE_STUDENT"));

        assertThat(overview.getStudentName()).isEqualTo("Vidya");
        assertThat(overview.getRollNumber()).isEqualTo("01");
        assertThat(overview.getDepartment()).isEqualTo("CSBS");
    }

    @Test
    void throwsNotFoundForGenuinelyUnlinkedStudentAccount() {
        User user = buildUser(9L, "unlinked", "unlinked@campus.local", Role.STUDENT);
        when(userRepository.findByUsername("unlinked")).thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
                studentSuccessService.getMySuccessDashboard(auth("unlinked", "ROLE_STUDENT")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("No student academic profile is linked to account 'unlinked@campus.local'");
    }

    private Authentication auth(String username, String role) {
        return new UsernamePasswordAuthenticationToken(
                username, "password", List.of(new SimpleGrantedAuthority(role)));
    }

    private User buildUser(Long id, String username, String email, Role role) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setUsername(username);
        u.setEmail(email);
        u.setRole(role);
        u.setFullName(username);
        return u;
    }

    private Student buildStudent(Long id, String roll, String name, String email, String dept, int sem) {
        Student s = new Student();
        ReflectionTestUtils.setField(s, "id", id);
        s.setRollNumber(roll);
        s.setName(name);
        s.setEmail(email);
        s.setDepartment(dept);
        s.setSemester(sem);
        return s;
    }

    private Attendance buildAttendance(LocalDate date, String subject, Faculty faculty, Student student, AttendanceStatus status) {
        Attendance a = new Attendance();
        a.setAttendanceDate(date);
        a.setSubject(subject);
        a.setFaculty(faculty);
        a.setStudent(student);
        a.setStatus(status);
        return a;
    }

    private ExamResult buildResult(
            String examName, String subject, LocalDate date,
            double marks, double max, double pass, double pct, ResultStatus status) {
        Examination exam = new Examination();
        ReflectionTestUtils.setField(exam, "id", 1L);
        exam.setExamName(examName);
        exam.setSubject(subject);
        exam.setExamDate(date);
        exam.setMaximumMarks((int) max);
        exam.setPassingMarks((int) pass);

        ExamResult result = new ExamResult();
        result.setExamination(exam);
        result.setMarksObtained(marks);
        result.setPercentage(pct);
        result.setResultStatus(status);
        return result;
    }
}
