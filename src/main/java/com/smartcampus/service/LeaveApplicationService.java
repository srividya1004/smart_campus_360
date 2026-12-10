package com.smartcampus.service;

import com.smartcampus.dto.LeaveAffectedClassDto;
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
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.LeaveApplicationRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LeaveApplicationService {

    private static final double ATTENDANCE_THRESHOLD = 75.0;

    private final LeaveApplicationRepository leaveApplicationRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AttendanceRepository attendanceRepository;

    public LeaveApplicationService(
            LeaveApplicationRepository leaveApplicationRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            TimetableEntryRepository timetableEntryRepository,
            AttendanceRepository attendanceRepository) {
        this.leaveApplicationRepository = leaveApplicationRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.attendanceRepository = attendanceRepository;
    }

    public List<LeaveApplicationDto> getLeaves(Authentication authentication, LeaveStatus statusFilter) {
        List<LeaveApplication> list;
        if (hasRole(authentication, "ROLE_ADMIN")) {
            list = leaveApplicationRepository.findAllByOrderByAppliedDateDescIdDesc();
        } else {
            User currentUser = resolveAuthenticatedUser(authentication);
            list = leaveApplicationRepository.findByApplicantUserIdOrderByAppliedDateDescIdDesc(currentUser.getId());
        }

        return list.stream()
                .filter(leave -> statusFilter == null || leave.getStatus() == statusFilter)
                .map(this::toDto)
                .toList();
    }

    public LeaveApplicationDto getLeaveById(Long id, Authentication authentication) {
        validateId(id);
        LeaveApplication leave = leaveApplicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave application not found with id: " + id));

        if (!hasRole(authentication, "ROLE_ADMIN")) {
            User currentUser = resolveAuthenticatedUser(authentication);
            if (!leave.getApplicantUser().getId().equals(currentUser.getId())) {
                throw new AccessDeniedException("You can view only your own leave applications");
            }
        }
        return toDto(leave);
    }

    @Transactional
    public LeaveApplicationDto applyLeave(LeaveApplicationDto dto, Authentication authentication) {
        User applicant = resolveAuthenticatedUser(authentication);
        LeaveApplicantRole applicantRole = resolveApplicantRole(applicant);
        validateDateRange(dto.getStartDate(), dto.getEndDate(), true);

        if (leaveApplicationRepository.existsOverlappingActiveLeave(
                applicant.getId(), dto.getStartDate(), dto.getEndDate(), null)) {
            throw new ConflictException("You already have a pending or approved leave overlapping these dates");
        }

        LeaveApplication entity = new LeaveApplication();
        entity.setApplicantUser(applicant);
        entity.setApplicantRole(applicantRole);
        entity.setStartDate(dto.getStartDate());
        entity.setEndDate(dto.getEndDate());
        entity.setReason(normalizeRequired(dto.getReason()));
        entity.setStatus(LeaveStatus.PENDING);
        entity.setAppliedDate(LocalDate.now());

        return toDto(leaveApplicationRepository.save(entity));
    }

    @Transactional
    public LeaveApplicationDto updateLeave(Long id, LeaveApplicationDto dto, Authentication authentication) {
        validateId(id);
        User currentUser = resolveAuthenticatedUser(authentication);
        LeaveApplication existing = leaveApplicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave application not found with id: " + id));

        if (!existing.getApplicantUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You can edit only your own leave applications");
        }
        if (existing.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Reviewed leave applications cannot be modified");
        }

        validateDateRange(dto.getStartDate(), dto.getEndDate(), true);
        if (leaveApplicationRepository.existsOverlappingActiveLeave(
                currentUser.getId(), dto.getStartDate(), dto.getEndDate(), id)) {
            throw new ConflictException("You already have a pending or approved leave overlapping these dates");
        }

        existing.setStartDate(dto.getStartDate());
        existing.setEndDate(dto.getEndDate());
        existing.setReason(normalizeRequired(dto.getReason()));

        return toDto(leaveApplicationRepository.save(existing));
    }

    @Transactional
    public void deleteLeave(Long id, Authentication authentication) {
        validateId(id);
        LeaveApplication existing = leaveApplicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave application not found with id: " + id));

        if (!hasRole(authentication, "ROLE_ADMIN")) {
            User currentUser = resolveAuthenticatedUser(authentication);
            if (!existing.getApplicantUser().getId().equals(currentUser.getId())) {
                throw new AccessDeniedException("You can delete only your own leave applications");
            }
        }
        if (existing.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Reviewed leave applications cannot be deleted");
        }

        leaveApplicationRepository.deleteById(id);
    }

    @Transactional
    public LeaveApplicationDto reviewLeave(Long id, LeaveReviewDto dto, Authentication authentication) {
        validateId(id);
        if (dto.getStatus() == null || dto.getStatus() == LeaveStatus.PENDING) {
            throw new BadRequestException("Review status must be APPROVED or REJECTED");
        }

        LeaveApplication existing = leaveApplicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave application not found with id: " + id));

        if (existing.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Leave application has already been reviewed");
        }

        User reviewer = resolveAuthenticatedUser(authentication);
        existing.setStatus(dto.getStatus());
        existing.setReviewedBy(reviewer);
        existing.setReviewDate(LocalDate.now());
        existing.setAdminRemarks(normalizeOptional(dto.getAdminRemarks()));

        return toDto(leaveApplicationRepository.save(existing));
    }

    public LeaveImpactDto checkLeaveImpact(LocalDate startDate, LocalDate endDate, Authentication authentication) {
        validateDateRange(startDate, endDate, false);
        User applicant = resolveAuthenticatedUser(authentication);
        LeaveApplicantRole applicantRole = resolveApplicantRole(applicant);

        LeaveImpactDto impact = new LeaveImpactDto();
        impact.setApplicantRole(applicantRole);
        impact.setStartDate(startDate);
        impact.setEndDate(endDate);
        impact.setRequestedDays(ChronoUnit.DAYS.between(startDate, endDate) + 1);

        if (applicantRole == LeaveApplicantRole.STUDENT) {
            computeStudentImpact(applicant, startDate, endDate, impact);
        } else {
            computeFacultyImpact(applicant, startDate, endDate, impact);
        }
        return impact;
    }

    private void computeStudentImpact(
            User applicant,
            LocalDate startDate,
            LocalDate endDate,
            LeaveImpactDto impact) {
        Student student = studentRepository.findByUserId(applicant.getId())
                .or(() -> studentRepository.findByEmailIgnoreCase(applicant.getEmail()))
                .or(() -> studentRepository.findByRollNumberIgnoreCase(applicant.getUsername()))
                .orElse(null);

        if (student == null) {
            impact.setTimetableAvailable(false);
            impact.setAttendanceAvailable(false);
            impact.setAffectedClasses(List.of());
            impact.setAffectedClassCount(0);
            impact.setSummaryMessage(
                    "No linked student academic profile found; timetable and attendance impact cannot be calculated.");
            return;
        }

        List<TimetableEntry> timetableEntries = (student.getDepartment() != null && student.getSemester() != null)
                ? timetableEntryRepository.findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
                        student.getDepartment(), student.getSemester())
                : List.of();

        boolean timetableAvailable = !timetableEntries.isEmpty();
        impact.setTimetableAvailable(timetableAvailable);

        List<LeaveAffectedClassDto> affected = timetableAvailable
                ? collectAffectedClasses(timetableEntries, startDate, endDate)
                : List.of();
        impact.setAffectedClasses(affected);
        impact.setAffectedClassCount(affected.size());

        List<Attendance> attendanceRecords =
                attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(student.getId());
        boolean attendanceAvailable = !attendanceRecords.isEmpty();
        impact.setAttendanceAvailable(attendanceAvailable);

        if (attendanceAvailable) {
            long total = attendanceRecords.size();
            long attended = attendanceRecords.stream()
                    .filter(r -> r.getStatus() == AttendanceStatus.PRESENT || r.getStatus() == AttendanceStatus.LATE)
                    .count();
            double currentPct = roundTwo((attended * 100.0) / total);
            impact.setCurrentTotalClasses(total);
            impact.setCurrentAttendedClasses(attended);
            impact.setCurrentAttendancePercentage(currentPct);

            if (timetableAvailable) {
                double projectedPct = roundTwo((attended * 100.0) / (total + affected.size()));
                impact.setProjectedAttendancePercentage(projectedPct);
                boolean belowThreshold = projectedPct < ATTENDANCE_THRESHOLD;
                impact.setBelowThresholdWarning(belowThreshold);
                if (belowThreshold) {
                    impact.setSummaryMessage(String.format(
                            "Warning: Missing %d scheduled class(es) is projected to lower your attendance from %.2f%% to %.2f%% (below 75.00%%).",
                            affected.size(), currentPct, projectedPct));
                } else {
                    impact.setSummaryMessage(String.format(
                            "Estimated %d scheduled class(es) affected. Projected attendance moves from %.2f%% to %.2f%% (at or above 75.00%%).",
                            affected.size(), currentPct, projectedPct));
                }
            } else {
                impact.setSummaryMessage(String.format(
                        "Current attendance is %.2f%% (%d/%d), but no timetable entries exist for %s Sem %s to project missed classes.",
                        currentPct, attended, total, student.getDepartment(), student.getSemester()));
            }
        } else if (timetableAvailable) {
            impact.setSummaryMessage(String.format(
                    "%d scheduled class(es) fall within the selected dates. Attendance records are not yet available to project your attendance percentage.",
                    affected.size()));
        } else {
            impact.setSummaryMessage(
                    "Neither timetable entries nor attendance records are available for your profile to calculate leave impact.");
        }
    }

    private void computeFacultyImpact(
            User applicant,
            LocalDate startDate,
            LocalDate endDate,
            LeaveImpactDto impact) {
        Faculty faculty = facultyRepository.findByEmailIgnoreCase(applicant.getEmail()).orElse(null);
        impact.setAttendanceAvailable(false);

        if (faculty == null) {
            impact.setTimetableAvailable(false);
            impact.setAffectedClasses(List.of());
            impact.setAffectedClassCount(0);
            impact.setSummaryMessage(
                    "No linked faculty profile found; scheduled teaching timetable impact cannot be calculated.");
            return;
        }

        List<TimetableEntry> entries =
                timetableEntryRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(faculty.getId());
        boolean timetableAvailable = !entries.isEmpty();
        impact.setTimetableAvailable(timetableAvailable);

        if (!timetableAvailable) {
            impact.setAffectedClasses(List.of());
            impact.setAffectedClassCount(0);
            impact.setSummaryMessage("No scheduled timetable classes are currently assigned to your faculty profile.");
            return;
        }

        List<LeaveAffectedClassDto> affected = collectAffectedClasses(entries, startDate, endDate);
        impact.setAffectedClasses(affected);
        impact.setAffectedClassCount(affected.size());
        impact.setSummaryMessage(affected.isEmpty()
                ? "None of your scheduled timetable classes fall within the requested leave dates."
                : String.format(
                        "%d scheduled teaching class(es) fall within your requested leave dates and may require alternate coverage.",
                        affected.size()));
    }

    private List<LeaveAffectedClassDto> collectAffectedClasses(
            List<TimetableEntry> entries,
            LocalDate startDate,
            LocalDate endDate) {
        List<LeaveAffectedClassDto> affected = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            for (TimetableEntry entry : entries) {
                if (entry.getDayOfWeek() == date.getDayOfWeek()) {
                    LeaveAffectedClassDto item = new LeaveAffectedClassDto();
                    item.setDate(date);
                    item.setDayOfWeek(date.getDayOfWeek());
                    item.setSubject(entry.getSubject());
                    item.setDepartment(entry.getDepartment());
                    item.setSemester(entry.getSemester());
                    item.setSection(entry.getSection());
                    item.setClassroom(entry.getClassroom());
                    item.setStartTime(entry.getStartTime());
                    item.setEndTime(entry.getEndTime());
                    item.setFacultyName(entry.getFaculty() != null ? entry.getFaculty().getName() : null);
                    affected.add(item);
                }
            }
        }
        return affected;
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, boolean disallowPastStart) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("Start date and end date are required");
        }
        if (disallowPastStart && startDate.isBefore(LocalDate.now())) {
            throw new BadRequestException("Leave start date cannot be in the past");
        }
        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("Leave end date cannot be before start date");
        }
        if (ChronoUnit.DAYS.between(startDate, endDate) > 180) {
            throw new BadRequestException("Leave duration cannot exceed 180 days in a single request");
        }
    }

    private User resolveAuthenticatedUser(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + authentication.getName()));
    }

    private LeaveApplicantRole resolveApplicantRole(User user) {
        if (user.getRole() == Role.STUDENT) {
            return LeaveApplicantRole.STUDENT;
        }
        if (user.getRole() == Role.FACULTY) {
            return LeaveApplicantRole.FACULTY;
        }
        throw new AccessDeniedException("Only students and faculty members can submit or check leave applications");
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Leave application id must be a positive number");
        }
    }

    private double roundTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private LeaveApplicationDto toDto(LeaveApplication entity) {
        LeaveApplicationDto dto = new LeaveApplicationDto();
        dto.setId(entity.getId());
        dto.setApplicantUserId(entity.getApplicantUser().getId());
        dto.setApplicantUsername(entity.getApplicantUser().getUsername());
        dto.setApplicantName(entity.getApplicantUser().getFullName());
        dto.setApplicantEmail(entity.getApplicantUser().getEmail());
        dto.setApplicantRole(entity.getApplicantRole());
        dto.setStartDate(entity.getStartDate());
        dto.setEndDate(entity.getEndDate());
        dto.setTotalDays(ChronoUnit.DAYS.between(entity.getStartDate(), entity.getEndDate()) + 1);
        dto.setReason(entity.getReason());
        dto.setStatus(entity.getStatus());
        dto.setAppliedDate(entity.getAppliedDate());
        if (entity.getReviewedBy() != null) {
            dto.setReviewedByUsername(entity.getReviewedBy().getUsername());
            dto.setReviewedByName(entity.getReviewedBy().getFullName());
        }
        dto.setReviewDate(entity.getReviewDate());
        dto.setAdminRemarks(entity.getAdminRemarks());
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
