package com.smartcampus.dto;

import com.smartcampus.entity.LeaveApplicantRole;

import java.time.LocalDate;
import java.util.List;

public class LeaveImpactDto {

    private LeaveApplicantRole applicantRole;
    private LocalDate startDate;
    private LocalDate endDate;
    private long requestedDays;
    private boolean timetableAvailable;
    private boolean attendanceAvailable;
    private int affectedClassCount;
    private List<LeaveAffectedClassDto> affectedClasses;
    private long currentTotalClasses;
    private long currentAttendedClasses;
    private Double currentAttendancePercentage;
    private Double projectedAttendancePercentage;
    private boolean belowThresholdWarning;
    private String summaryMessage;

    public LeaveApplicantRole getApplicantRole() {
        return applicantRole;
    }

    public void setApplicantRole(LeaveApplicantRole applicantRole) {
        this.applicantRole = applicantRole;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public long getRequestedDays() {
        return requestedDays;
    }

    public void setRequestedDays(long requestedDays) {
        this.requestedDays = requestedDays;
    }

    public boolean isTimetableAvailable() {
        return timetableAvailable;
    }

    public void setTimetableAvailable(boolean timetableAvailable) {
        this.timetableAvailable = timetableAvailable;
    }

    public boolean isAttendanceAvailable() {
        return attendanceAvailable;
    }

    public void setAttendanceAvailable(boolean attendanceAvailable) {
        this.attendanceAvailable = attendanceAvailable;
    }

    public int getAffectedClassCount() {
        return affectedClassCount;
    }

    public void setAffectedClassCount(int affectedClassCount) {
        this.affectedClassCount = affectedClassCount;
    }

    public List<LeaveAffectedClassDto> getAffectedClasses() {
        return affectedClasses;
    }

    public void setAffectedClasses(List<LeaveAffectedClassDto> affectedClasses) {
        this.affectedClasses = affectedClasses;
    }

    public long getCurrentTotalClasses() {
        return currentTotalClasses;
    }

    public void setCurrentTotalClasses(long currentTotalClasses) {
        this.currentTotalClasses = currentTotalClasses;
    }

    public long getCurrentAttendedClasses() {
        return currentAttendedClasses;
    }

    public void setCurrentAttendedClasses(long currentAttendedClasses) {
        this.currentAttendedClasses = currentAttendedClasses;
    }

    public Double getCurrentAttendancePercentage() {
        return currentAttendancePercentage;
    }

    public void setCurrentAttendancePercentage(Double currentAttendancePercentage) {
        this.currentAttendancePercentage = currentAttendancePercentage;
    }

    public Double getProjectedAttendancePercentage() {
        return projectedAttendancePercentage;
    }

    public void setProjectedAttendancePercentage(Double projectedAttendancePercentage) {
        this.projectedAttendancePercentage = projectedAttendancePercentage;
    }

    public boolean isBelowThresholdWarning() {
        return belowThresholdWarning;
    }

    public void setBelowThresholdWarning(boolean belowThresholdWarning) {
        this.belowThresholdWarning = belowThresholdWarning;
    }

    public String getSummaryMessage() {
        return summaryMessage;
    }

    public void setSummaryMessage(String summaryMessage) {
        this.summaryMessage = summaryMessage;
    }
}
