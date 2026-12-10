package com.smartcampus.service;

import com.smartcampus.dto.CampusReadinessDto;
import com.smartcampus.dto.ReadinessCategoryDto;
import com.smartcampus.dto.RecoveryRecommendationDto;
import com.smartcampus.dto.StudentSuccessOverviewDto;
import com.smartcampus.dto.SuccessExamItemDto;
import com.smartcampus.dto.SuccessTimelineItemDto;
import com.smartcampus.entity.AcademicRiskLevel;
import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.LeaveApplication;
import com.smartcampus.entity.LeaveStatus;
import com.smartcampus.entity.PlacementApplication;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.LeaveApplicationRepository;
import com.smartcampus.repository.PlacementApplicationRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StudentSuccessService {

    private static final int TIMELINE_LIMIT = 25;

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExamResultRepository examResultRepository;
    private final PlacementApplicationRepository placementApplicationRepository;
    private final LeaveApplicationRepository leaveApplicationRepository;

    public StudentSuccessService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            AttendanceRepository attendanceRepository,
            ExamResultRepository examResultRepository,
            PlacementApplicationRepository placementApplicationRepository,
            LeaveApplicationRepository leaveApplicationRepository) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.examResultRepository = examResultRepository;
        this.placementApplicationRepository = placementApplicationRepository;
        this.leaveApplicationRepository = leaveApplicationRepository;
    }

    public StudentSuccessOverviewDto getMySuccessDashboard(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + authentication.getName()));

        Student student = studentRepository.findByUserId(user.getId())
                .or(() -> studentRepository.findByEmailIgnoreCase(user.getEmail()))
                .or(() -> studentRepository.findByRollNumberIgnoreCase(user.getUsername()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No student academic profile is linked to account '" + user.getEmail() + "'"));

        return buildOverview(student, user);
    }

    public StudentSuccessOverviewDto getStudentSuccessDashboard(Long studentId, Authentication authentication) {
        if (!hasRole(authentication, "ROLE_ADMIN")) {
            throw new AccessDeniedException("Only administrators can inspect other students' success dashboards");
        }
        if (studentId == null || studentId <= 0) {
            throw new BadRequestException("Student id must be a positive number");
        }
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));
        User linkedUser = resolveLinkedStudentUser(student).orElse(null);
        return buildOverview(student, linkedUser);
    }

    private StudentSuccessOverviewDto buildOverview(Student student, User linkedUser) {
        List<Attendance> attendanceRecords =
                attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(student.getId());
        List<ExamResult> examResults =
                examResultRepository.findByStudentIdOrderByExaminationExamDateDescIdDesc(student.getId());
        List<PlacementApplication> placementApps =
                placementApplicationRepository.findByStudentIdOrderByApplicationDateDescIdDesc(student.getId());
        List<LeaveApplication> reviewedLeaves = linkedUser != null
                ? leaveApplicationRepository.findByApplicantUserIdAndStatusInOrderByReviewDateDescIdDesc(
                        linkedUser.getId(), List.of(LeaveStatus.APPROVED, LeaveStatus.REJECTED))
                : List.of();

        StudentSuccessOverviewDto dto = new StudentSuccessOverviewDto();
        dto.setStudentId(student.getId());
        dto.setStudentName(student.getName());
        dto.setRollNumber(student.getRollNumber());
        dto.setDepartment(student.getDepartment());
        dto.setSemester(student.getSemester());

        boolean attendanceAvailable = !attendanceRecords.isEmpty();
        long totalClasses = attendanceRecords.size();
        long attendedClasses = attendanceRecords.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.PRESENT || a.getStatus() == AttendanceStatus.LATE)
                .count();
        Double attendancePct = attendanceAvailable ? roundTwo((attendedClasses * 100.0) / totalClasses) : null;

        dto.setAttendanceAvailable(attendanceAvailable);
        dto.setTotalAttendanceClasses(totalClasses);
        dto.setAttendedClasses(attendedClasses);
        dto.setAttendancePercentage(attendancePct);

        boolean marksAvailable = !examResults.isEmpty();
        int passedCount = (int) examResults.stream().filter(r -> r.getResultStatus() == ResultStatus.PASS).count();
        int failedCount = examResults.size() - passedCount;
        Double avgMarksPct = marksAvailable
                ? roundTwo(examResults.stream().mapToDouble(ExamResult::getPercentage).average().orElse(0.0))
                : null;

        dto.setMarksAvailable(marksAvailable);
        dto.setExamCount(examResults.size());
        dto.setPassedExamCount(passedCount);
        dto.setFailedExamCount(failedCount);
        dto.setAverageMarksPercentage(avgMarksPct);
        dto.setExamResults(examResults.stream().map(this::toExamItem).toList());

        AcademicRiskLevel riskLevel = computeRiskLevel(attendancePct, avgMarksPct);
        dto.setRiskLevel(riskLevel);
        dto.setRiskReasons(buildRiskReasons(attendancePct, avgMarksPct));
        dto.setRecommendations(buildRecommendations(attendancePct, avgMarksPct, examResults));
        dto.setReadinessScore(buildReadinessScore(attendanceRecords, attendancePct, examResults, avgMarksPct, placementApps, reviewedLeaves));
        dto.setTimeline(buildTimeline(attendanceRecords, examResults, placementApps, reviewedLeaves));

        return dto;
    }

    private AcademicRiskLevel computeRiskLevel(Double attendancePct, Double avgMarksPct) {
        if ((attendancePct != null && attendancePct < 65.0)
                || (avgMarksPct != null && avgMarksPct < 40.0)) {
            return AcademicRiskLevel.HIGH;
        }
        if ((attendancePct != null && attendancePct < 75.0)
                || (avgMarksPct != null && avgMarksPct < 50.0)) {
            return AcademicRiskLevel.MEDIUM;
        }
        return AcademicRiskLevel.LOW;
    }

    private List<String> buildRiskReasons(Double attendancePct, Double avgMarksPct) {
        List<String> reasons = new ArrayList<>();
        if (attendancePct == null) {
            reasons.add("Attendance data is not yet available; attendance was not scored.");
        } else if (attendancePct < 65.0) {
            reasons.add(String.format("Attendance is %.2f%%, which is critically below the 65%% threshold.", attendancePct));
        } else if (attendancePct < 75.0) {
            reasons.add(String.format("Attendance is %.2f%%, which is below the 75%% minimum requirement.", attendancePct));
        } else {
            reasons.add(String.format("Attendance is %.2f%% (at or above 75%% target).", attendancePct));
        }

        if (avgMarksPct == null) {
            reasons.add("Examination marks are not yet available; marks were not scored.");
        } else if (avgMarksPct < 40.0) {
            reasons.add(String.format("Average examination score is %.2f%%, which is below the 40%% critical threshold.", avgMarksPct));
        } else if (avgMarksPct < 50.0) {
            reasons.add(String.format("Average examination score is %.2f%%, which is below the 50%% target.", avgMarksPct));
        } else {
            reasons.add(String.format("Average examination score is %.2f%% (healthy academic standing).", avgMarksPct));
        }
        return reasons;
    }

    private List<RecoveryRecommendationDto> buildRecommendations(
            Double attendancePct,
            Double avgMarksPct,
            List<ExamResult> examResults) {
        List<RecoveryRecommendationDto> recommendations = new ArrayList<>();
        boolean lowAttendance = attendancePct != null && attendancePct < 75.0;
        boolean lowMarks = avgMarksPct != null && avgMarksPct < 50.0;

        if (lowAttendance && lowMarks) {
            recommendations.add(new RecoveryRecommendationDto(
                    "Combined Academic Recovery Plan",
                    "HIGH",
                    String.format("Both attendance (%.2f%%) and examination average (%.2f%%) are below recommended thresholds.",
                            attendancePct, avgMarksPct),
                    "Prioritize attending all upcoming scheduled sessions for the next 4 weeks while scheduling daily 45-minute revision blocks for your weakest subjects and meeting your course faculty."
            ));
        }

        if (lowAttendance) {
            String priority = attendancePct < 65.0 ? "HIGH" : "MEDIUM";
            recommendations.add(new RecoveryRecommendationDto(
                    "Attendance Recovery",
                    priority,
                    String.format("Current attendance stands at %.2f%% (target: 75.00%%+).", attendancePct),
                    "Attend all upcoming timetable classes regularly and use the Leave Impact Checker before requesting optional leave so your percentage recovers above 75%."
            ));
        }

        List<String> weakSubjects = examResults.stream()
                .filter(r -> r.getResultStatus() == ResultStatus.FAIL || r.getPercentage() < 50.0)
                .map(r -> r.getExamination().getSubject())
                .distinct()
                .toList();

        if (lowMarks || !weakSubjects.isEmpty()) {
            String priority = (avgMarksPct != null && avgMarksPct < 40.0) ? "HIGH" : "MEDIUM";
            String subjectFocus = weakSubjects.isEmpty()
                    ? "core examination subjects"
                    : String.join(", ", weakSubjects);
            String reason = avgMarksPct != null
                    ? String.format("Average marks are %.2f%% with weak performance in: %s.", avgMarksPct, subjectFocus)
                    : "One or more examinations require score improvement in: " + subjectFocus + ".";
            recommendations.add(new RecoveryRecommendationDto(
                    "Examination & Subject Revision",
                    priority,
                    reason,
                    "Revise core concepts in " + subjectFocus + ", practice previous question papers, and review graded answer sheets with your subject faculty."
            ));
        }

        if (attendancePct == null) {
            recommendations.add(new RecoveryRecommendationDto(
                    "Attendance Tracking",
                    "INFO",
                    "No attendance records have been recorded for your profile yet.",
                    "Once faculty mark class attendance, your live attendance percentage and recovery alerts will appear automatically."
            ));
        }

        if (avgMarksPct == null) {
            recommendations.add(new RecoveryRecommendationDto(
                    "Examination Tracking",
                    "INFO",
                    "No graded examination results have been published for your profile yet.",
                    "Examination performance metrics and subject-level recovery guidance will populate as results are entered."
            ));
        }

        if (!lowAttendance && !lowMarks && weakSubjects.isEmpty()
                && (attendancePct != null || avgMarksPct != null)) {
            recommendations.add(new RecoveryRecommendationDto(
                    "Academic Momentum",
                    "LOW",
                    "Your available attendance and examination metrics meet or exceed campus benchmarks.",
                    "Maintain consistent class attendance and explore eligible open placement drives to build your Campus Readiness Score."
            ));
        }

        return recommendations;
    }

    private CampusReadinessDto buildReadinessScore(
            List<Attendance> attendanceRecords,
            Double attendancePct,
            List<ExamResult> examResults,
            Double avgMarksPct,
            List<PlacementApplication> placementApps,
            List<LeaveApplication> reviewedLeaves) {

        List<ReadinessCategoryDto> categories = new ArrayList<>();

        // 1. Attendance (30 points)
        if (attendancePct != null) {
            double pts = roundTwo((attendancePct / 100.0) * 30.0);
            categories.add(new ReadinessCategoryDto(
                    "Attendance",
                    30.0,
                    pts,
                    true,
                    String.format("%.2f%% attendance across %d recorded classes", attendancePct, attendanceRecords.size())
            ));
        } else {
            categories.add(new ReadinessCategoryDto(
                    "Attendance",
                    30.0,
                    null,
                    false,
                    "Unavailable: no attendance records found"
            ));
        }

        // 2. Academic Performance (40 points)
        if (avgMarksPct != null) {
            double pts = roundTwo((avgMarksPct / 100.0) * 40.0);
            categories.add(new ReadinessCategoryDto(
                    "Academic Performance",
                    40.0,
                    pts,
                    true,
                    String.format("%.2f%% average marks across %d examination(s)", avgMarksPct, examResults.size())
            ));
        } else {
            categories.add(new ReadinessCategoryDto(
                    "Academic Performance",
                    40.0,
                    null,
                    false,
                    "Unavailable: no examination results published"
            ));
        }

        // 3. Placement Activity (20 points)
        if (!placementApps.isEmpty()) {
            double base = placementApps.size() >= 2 ? 15.0 : 12.0;
            boolean progressed = placementApps.stream().anyMatch(app ->
                    app.getStatus() == ApplicationStatus.SHORTLISTED
                            || app.getStatus() == ApplicationStatus.SELECTED);
            double pts = Math.min(20.0, progressed ? base + 5.0 : base);
            categories.add(new ReadinessCategoryDto(
                    "Placement Activity",
                    20.0,
                    pts,
                    true,
                    String.format("%d placement application(s)%s",
                            placementApps.size(),
                            progressed ? " including shortlisted/selected progress" : "")
            ));
        } else {
            categories.add(new ReadinessCategoryDto(
                    "Placement Activity",
                    20.0,
                    null,
                    false,
                    "Unavailable: no placement applications submitted yet"
            ));
        }

        // 4. Academic Engagement (10 points)
        boolean hasEngagementData = !attendanceRecords.isEmpty() || !examResults.isEmpty() || !reviewedLeaves.isEmpty();
        if (hasEngagementData) {
            long distinctSubjects = attendanceRecords.stream()
                    .map(a -> a.getSubject().trim().toLowerCase())
                    .distinct()
                    .count();
            double subjectPts = distinctSubjects * 2.0;
            double examPts = examResults.size() * 2.0;
            double pts = Math.min(10.0, roundTwo(subjectPts + examPts));
            if (pts == 0.0 && !reviewedLeaves.isEmpty()) {
                pts = 5.0;
            }
            categories.add(new ReadinessCategoryDto(
                    "Academic Engagement",
                    10.0,
                    pts,
                    true,
                    String.format("%d distinct attended subject(s), %d exam(s) taken", distinctSubjects, examResults.size())
            ));
        } else {
            categories.add(new ReadinessCategoryDto(
                    "Academic Engagement",
                    10.0,
                    null,
                    false,
                    "Unavailable: no recorded class, exam, or leave activity yet"
            ));
        }

        double rawPossible = categories.stream()
                .filter(ReadinessCategoryDto::isAvailable)
                .mapToDouble(ReadinessCategoryDto::getMaxPoints)
                .sum();
        double rawEarned = categories.stream()
                .filter(ReadinessCategoryDto::isAvailable)
                .mapToDouble(c -> c.getEarnedPoints() != null ? c.getEarnedPoints() : 0.0)
                .sum();
        long availableCount = categories.stream().filter(ReadinessCategoryDto::isAvailable).count();

        CampusReadinessDto readiness = new CampusReadinessDto();
        readiness.setRawPointsEarned(roundTwo(rawEarned));
        readiness.setRawPointsPossible(roundTwo(rawPossible));
        readiness.setCategories(categories);

        if (rawPossible <= 0.0) {
            readiness.setNormalizedScore(null);
            readiness.setExplanation(
                    "No academic, attendance, engagement, or placement records are currently available to compute a readiness score.");
        } else {
            double normalized = roundTwo((rawEarned / rawPossible) * 100.0);
            readiness.setNormalizedScore(normalized);
            readiness.setExplanation(String.format(
                    "Earned %.2f / %.2f points across %d available category(ies), normalized to %.2f / 100.",
                    rawEarned, rawPossible, availableCount, normalized));
        }

        return readiness;
    }

    private List<SuccessTimelineItemDto> buildTimeline(
            List<Attendance> attendanceRecords,
            List<ExamResult> examResults,
            List<PlacementApplication> placementApps,
            List<LeaveApplication> reviewedLeaves) {
        List<SuccessTimelineItemDto> events = new ArrayList<>();

        for (Attendance att : attendanceRecords) {
            events.add(new SuccessTimelineItemDto(
                    att.getAttendanceDate(),
                    "ATTENDANCE",
                    "Class Attendance: " + att.getSubject(),
                    "Marked by " + att.getFaculty().getName(),
                    att.getStatus().name()
            ));
        }

        for (ExamResult result : examResults) {
            events.add(new SuccessTimelineItemDto(
                    result.getExamination().getExamDate(),
                    "EXAMINATION",
                    result.getExamination().getExamName() + " - " + result.getExamination().getSubject(),
                    String.format("Scored %.2f / %d (%.2f%%)",
                            result.getMarksObtained(), result.getExamination().getMaximumMarks(), result.getPercentage()),
                    result.getResultStatus().name()
            ));
        }

        for (PlacementApplication app : placementApps) {
            events.add(new SuccessTimelineItemDto(
                    app.getApplicationDate(),
                    "PLACEMENT",
                    app.getPlacementDrive().getCompany().getCompanyName() + " - " + app.getPlacementDrive().getJobRole(),
                    String.format("Applied with CGPA %.2f (Drive Date: %s)",
                            app.getStudentCgpa(), app.getPlacementDrive().getDriveDate()),
                    app.getStatus().name()
            ));
        }

        for (LeaveApplication leave : reviewedLeaves) {
            LocalDate eventDate = leave.getReviewDate() != null ? leave.getReviewDate() : leave.getStartDate();
            events.add(new SuccessTimelineItemDto(
                    eventDate,
                    "LEAVE",
                    "Leave " + leave.getStatus().name() + ": " + leave.getStartDate() + " to " + leave.getEndDate(),
                    leave.getAdminRemarks() != null
                            ? leave.getReason() + " (Remarks: " + leave.getAdminRemarks() + ")"
                            : leave.getReason(),
                    leave.getStatus().name()
            ));
        }

        return events.stream()
                .sorted(Comparator.comparing(
                        SuccessTimelineItemDto::getDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(TIMELINE_LIMIT)
                .collect(Collectors.toList());
    }

    private Optional<User> resolveLinkedStudentUser(Student student) {
        if (student.getUser() != null) {
            return Optional.of(student.getUser());
        }
        if (student.getEmail() != null) {
            Optional<User> byEmail = userRepository.findByEmail(student.getEmail());
            if (byEmail.isPresent()) {
                return byEmail;
            }
        }
        if (student.getRollNumber() != null) {
            return userRepository.findByUsername(student.getRollNumber());
        }
        return Optional.empty();
    }

    private SuccessExamItemDto toExamItem(ExamResult result) {
        SuccessExamItemDto dto = new SuccessExamItemDto();
        dto.setExamId(result.getExamination().getId());
        dto.setExamName(result.getExamination().getExamName());
        dto.setSubject(result.getExamination().getSubject());
        dto.setExamDate(result.getExamination().getExamDate());
        Integer maximumMarks = result.getExamination().getMaximumMarks();
        Integer passingMarks = result.getExamination().getPassingMarks();
        dto.setMarksObtained(result.getMarksObtained());
        dto.setMaximumMarks(maximumMarks != null ? maximumMarks.doubleValue() : null);
        dto.setPassingMarks(passingMarks != null ? passingMarks.doubleValue() : null);
        dto.setPercentage(result.getPercentage());
        dto.setResultStatus(result.getResultStatus());
        return dto;
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private double roundTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
