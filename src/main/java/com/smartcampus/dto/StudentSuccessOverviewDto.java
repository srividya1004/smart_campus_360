package com.smartcampus.dto;

import com.smartcampus.entity.AcademicRiskLevel;

import java.util.List;

public class StudentSuccessOverviewDto {

    private Long studentId;
    private String studentName;
    private String rollNumber;
    private String department;
    private Integer semester;

    private boolean attendanceAvailable;
    private long totalAttendanceClasses;
    private long attendedClasses;
    private Double attendancePercentage;

    private boolean marksAvailable;
    private int examCount;
    private int passedExamCount;
    private int failedExamCount;
    private Double averageMarksPercentage;
    private List<SuccessExamItemDto> examResults;

    private AcademicRiskLevel riskLevel;
    private List<String> riskReasons;
    private List<RecoveryRecommendationDto> recommendations;
    private CampusReadinessDto readinessScore;
    private List<SuccessTimelineItemDto> timeline;

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Integer getSemester() {
        return semester;
    }

    public void setSemester(Integer semester) {
        this.semester = semester;
    }

    public boolean isAttendanceAvailable() {
        return attendanceAvailable;
    }

    public void setAttendanceAvailable(boolean attendanceAvailable) {
        this.attendanceAvailable = attendanceAvailable;
    }

    public long getTotalAttendanceClasses() {
        return totalAttendanceClasses;
    }

    public void setTotalAttendanceClasses(long totalAttendanceClasses) {
        this.totalAttendanceClasses = totalAttendanceClasses;
    }

    public long getAttendedClasses() {
        return attendedClasses;
    }

    public void setAttendedClasses(long attendedClasses) {
        this.attendedClasses = attendedClasses;
    }

    public Double getAttendancePercentage() {
        return attendancePercentage;
    }

    public void setAttendancePercentage(Double attendancePercentage) {
        this.attendancePercentage = attendancePercentage;
    }

    public boolean isMarksAvailable() {
        return marksAvailable;
    }

    public void setMarksAvailable(boolean marksAvailable) {
        this.marksAvailable = marksAvailable;
    }

    public int getExamCount() {
        return examCount;
    }

    public void setExamCount(int examCount) {
        this.examCount = examCount;
    }

    public int getPassedExamCount() {
        return passedExamCount;
    }

    public void setPassedExamCount(int passedExamCount) {
        this.passedExamCount = passedExamCount;
    }

    public int getFailedExamCount() {
        return failedExamCount;
    }

    public void setFailedExamCount(int failedExamCount) {
        this.failedExamCount = failedExamCount;
    }

    public Double getAverageMarksPercentage() {
        return averageMarksPercentage;
    }

    public void setAverageMarksPercentage(Double averageMarksPercentage) {
        this.averageMarksPercentage = averageMarksPercentage;
    }

    public List<SuccessExamItemDto> getExamResults() {
        return examResults;
    }

    public void setExamResults(List<SuccessExamItemDto> examResults) {
        this.examResults = examResults;
    }

    public AcademicRiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(AcademicRiskLevel riskLevel) {
        this.riskLevel = riskLevel;
    }

    public List<String> getRiskReasons() {
        return riskReasons;
    }

    public void setRiskReasons(List<String> riskReasons) {
        this.riskReasons = riskReasons;
    }

    public List<RecoveryRecommendationDto> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<RecoveryRecommendationDto> recommendations) {
        this.recommendations = recommendations;
    }

    public CampusReadinessDto getReadinessScore() {
        return readinessScore;
    }

    public void setReadinessScore(CampusReadinessDto readinessScore) {
        this.readinessScore = readinessScore;
    }

    public List<SuccessTimelineItemDto> getTimeline() {
        return timeline;
    }

    public void setTimeline(List<SuccessTimelineItemDto> timeline) {
        this.timeline = timeline;
    }
}
