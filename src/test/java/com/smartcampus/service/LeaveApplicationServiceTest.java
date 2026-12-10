package com.smartcampus.service;

import com.smartcampus.dto.LeaveApplicationDto;
import com.smartcampus.dto.LeaveImpactDto;
import com.smartcampus.dto.LeaveReviewDto;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.LeaveApplicantRole;
import com.smartcampus.entity.LeaveApplication;
import com.smartcampus.entity.LeaveStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.LeaveApplicationRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaveApplicationServiceTest {

    @Mock
    private LeaveApplicationRepository leaveApplicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @InjectMocks
    private LeaveApplicationService leaveApplicationService;

    @Test
    void studentCanSubmitLeaveAndPreventsInvalidAndOverlappingDates() {
        User studentUser = buildUser(10L, "student1", "student1@campus.edu", Role.STUDENT);
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));

        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        LeaveApplicationDto validReq = new LeaveApplicationDto();
        validReq.setStartDate(nextMonday);
        validReq.setEndDate(nextMonday.plusDays(1));
        validReq.setReason("Family function");

        when(leaveApplicationRepository.existsOverlappingActiveLeave(10L, nextMonday, nextMonday.plusDays(1), null))
                .thenReturn(false);
        when(leaveApplicationRepository.save(any(LeaveApplication.class))).thenAnswer(inv -> {
            LeaveApplication saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        LeaveApplicationDto created = leaveApplicationService.applyLeave(validReq, auth("student1", "ROLE_STUDENT"));
        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getApplicantRole()).isEqualTo(LeaveApplicantRole.STUDENT);
        assertThat(created.getStatus()).isEqualTo(LeaveStatus.PENDING);
        assertThat(created.getTotalDays()).isEqualTo(2L);

        // End before start
        LeaveApplicationDto invalidOrder = new LeaveApplicationDto();
        invalidOrder.setStartDate(nextMonday.plusDays(2));
        invalidOrder.setEndDate(nextMonday);
        invalidOrder.setReason("Invalid dates");
        assertThatThrownBy(() -> leaveApplicationService.applyLeave(invalidOrder, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be before start date");

        // Overlapping request
        when(leaveApplicationRepository.existsOverlappingActiveLeave(10L, nextMonday, nextMonday.plusDays(1), null))
                .thenReturn(true);
        assertThatThrownBy(() -> leaveApplicationService.applyLeave(validReq, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("overlapping");
    }

    @Test
    void preventsEditingOrDeletingReviewedLeaveApplications() {
        User studentUser = buildUser(10L, "student1", "student1@campus.edu", Role.STUDENT);
        LeaveApplication approved = new LeaveApplication();
        ReflectionTestUtils.setField(approved, "id", 5L);
        approved.setApplicantUser(studentUser);
        approved.setApplicantRole(LeaveApplicantRole.STUDENT);
        approved.setStartDate(LocalDate.now().plusDays(2));
        approved.setEndDate(LocalDate.now().plusDays(3));
        approved.setStatus(LeaveStatus.APPROVED);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(leaveApplicationRepository.findWithDetailsById(5L)).thenReturn(Optional.of(approved));

        LeaveApplicationDto editReq = new LeaveApplicationDto();
        editReq.setStartDate(LocalDate.now().plusDays(4));
        editReq.setEndDate(LocalDate.now().plusDays(5));
        editReq.setReason("Changed reason");

        assertThatThrownBy(() -> leaveApplicationService.updateLeave(5L, editReq, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Reviewed leave applications cannot be modified");

        assertThatThrownBy(() -> leaveApplicationService.deleteLeave(5L, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Reviewed leave applications cannot be deleted");
    }

    @Test
    void adminCanApproveAndRejectPendingLeaveAndCannotReReview() {
        User adminUser = buildUser(1L, "admin", "admin@campus.edu", Role.ADMIN);
        User facultyUser = buildUser(20L, "faculty1", "faculty1@campus.edu", Role.FACULTY);

        LeaveApplication pending = new LeaveApplication();
        ReflectionTestUtils.setField(pending, "id", 9L);
        pending.setApplicantUser(facultyUser);
        pending.setApplicantRole(LeaveApplicantRole.FACULTY);
        pending.setStartDate(LocalDate.now().plusDays(3));
        pending.setEndDate(LocalDate.now().plusDays(4));
        pending.setReason("Conference presentation");
        pending.setStatus(LeaveStatus.PENDING);

        LeaveReviewDto review = new LeaveReviewDto();
        review.setStatus(LeaveStatus.APPROVED);
        review.setAdminRemarks("Proceed after arranging substitute faculty");

        when(leaveApplicationRepository.findWithDetailsById(9L)).thenReturn(Optional.of(pending));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(adminUser));
        when(leaveApplicationRepository.save(pending)).thenReturn(pending);

        LeaveApplicationDto reviewed = leaveApplicationService.reviewLeave(9L, review, auth("admin", "ROLE_ADMIN"));
        assertThat(reviewed.getStatus()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(reviewed.getReviewedByUsername()).isEqualTo("admin");
        assertThat(reviewed.getAdminRemarks()).isEqualTo("Proceed after arranging substitute faculty");

        // Re-review blocked
        LeaveReviewDto secondReview = new LeaveReviewDto();
        secondReview.setStatus(LeaveStatus.REJECTED);
        assertThatThrownBy(() -> leaveApplicationService.reviewLeave(9L, secondReview, auth("admin", "ROLE_ADMIN")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been reviewed");

        verify(leaveApplicationRepository).save(pending);
    }

    @Test
    void studentLeaveImpactWarnsWhenProjectedAttendanceFallsBelow75Percent() {
        User studentUser = buildUser(10L, "student1", "student1@campus.edu", Role.STUDENT);
        Student student = new Student();
        ReflectionTestUtils.setField(student, "id", 5L);
        student.setDepartment("Computer Science");
        student.setSemester(6);

        Faculty faculty = new Faculty();
        faculty.setName("Dr. Meera Nair");

        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        TimetableEntry mondayClass1 = buildTimetable("Computer Science", 6, "A", "Algorithms", faculty, "R101", DayOfWeek.MONDAY, LocalTime.of(9, 0));
        TimetableEntry mondayClass2 = buildTimetable("Computer Science", 6, "A", "DBMS", faculty, "R102", DayOfWeek.MONDAY, LocalTime.of(10, 0));

        // Current: 4 PRESENT out of 5 = 80.0%
        // Missing 2 Monday classes => projected 4 / (5 + 2) = 57.14% (< 75% => warning!)
        List<Attendance> records = List.of(
                buildAttendance(AttendanceStatus.PRESENT),
                buildAttendance(AttendanceStatus.PRESENT),
                buildAttendance(AttendanceStatus.PRESENT),
                buildAttendance(AttendanceStatus.PRESENT),
                buildAttendance(AttendanceStatus.ABSENT)
        );

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));
        when(timetableEntryRepository.findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc("Computer Science", 6))
                .thenReturn(List.of(mondayClass1, mondayClass2));
        when(attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(5L)).thenReturn(records);

        LeaveImpactDto impact = leaveApplicationService.checkLeaveImpact(
                nextMonday, nextMonday, auth("student1", "ROLE_STUDENT"));

        assertThat(impact.isTimetableAvailable()).isTrue();
        assertThat(impact.isAttendanceAvailable()).isTrue();
        assertThat(impact.getAffectedClassCount()).isEqualTo(2);
        assertThat(impact.getCurrentAttendancePercentage()).isEqualTo(80.0);
        assertThat(impact.getProjectedAttendancePercentage()).isEqualTo(57.14);
        assertThat(impact.isBelowThresholdWarning()).isTrue();
        assertThat(impact.getSummaryMessage()).contains("below 75.00%");
    }

    @Test
    void facultyLeaveImpactListsScheduledTeachingClassesAndHandlesUserIsolation() {
        User facultyUser = buildUser(20L, "faculty1", "faculty1@campus.edu", Role.FACULTY);
        Faculty faculty = new Faculty();
        ReflectionTestUtils.setField(faculty, "id", 2L);
        faculty.setName("Prof. Kiran Rao");

        LocalDate nextTuesday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.TUESDAY));
        TimetableEntry tuesdayLecture = buildTimetable("Computer Science", 4, "B", "Operating Systems", faculty, "R202", DayOfWeek.TUESDAY, LocalTime.of(11, 0));

        when(userRepository.findByUsername("faculty1")).thenReturn(Optional.of(facultyUser));
        when(facultyRepository.findByEmailIgnoreCase("faculty1@campus.edu")).thenReturn(Optional.of(faculty));
        when(timetableEntryRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(2L))
                .thenReturn(List.of(tuesdayLecture));

        LeaveImpactDto impact = leaveApplicationService.checkLeaveImpact(
                nextTuesday, nextTuesday, auth("faculty1", "ROLE_FACULTY"));

        assertThat(impact.getApplicantRole()).isEqualTo(LeaveApplicantRole.FACULTY);
        assertThat(impact.isTimetableAvailable()).isTrue();
        assertThat(impact.getAffectedClassCount()).isEqualTo(1);
        assertThat(impact.getAffectedClasses().get(0).getSubject()).isEqualTo("Operating Systems");

        // User isolation check
        User otherStudent = buildUser(99L, "student2", "student2@campus.edu", Role.STUDENT);
        LeaveApplication otherLeave = new LeaveApplication();
        ReflectionTestUtils.setField(otherLeave, "id", 77L);
        otherLeave.setApplicantUser(otherStudent);
        when(leaveApplicationRepository.findWithDetailsById(77L)).thenReturn(Optional.of(otherLeave));

        assertThatThrownBy(() -> leaveApplicationService.getLeaveById(77L, auth("faculty1", "ROLE_FACULTY")))
                .isInstanceOf(AccessDeniedException.class);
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

    private TimetableEntry buildTimetable(
            String dept, int sem, String section, String subject, Faculty faculty,
            String room, DayOfWeek day, LocalTime start) {
        TimetableEntry entry = new TimetableEntry();
        entry.setDepartment(dept);
        entry.setSemester(sem);
        entry.setSection(section);
        entry.setSubject(subject);
        entry.setFaculty(faculty);
        entry.setClassroom(room);
        entry.setDayOfWeek(day);
        entry.setStartTime(start);
        entry.setEndTime(start.plusHours(1));
        return entry;
    }

    private Attendance buildAttendance(AttendanceStatus status) {
        Attendance a = new Attendance();
        a.setStatus(status);
        return a;
    }
}
