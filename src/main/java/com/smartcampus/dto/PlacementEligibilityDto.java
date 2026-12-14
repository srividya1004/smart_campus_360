package com.smartcampus.dto;

import java.util.List;

public class PlacementEligibilityDto {

    private Long driveId;
    private boolean eligible;
    private boolean alreadyApplied;
    private String studentDepartment;
    private Integer studentSemester;
    private Double studentComputedCgpa;
    private int studentActiveBacklogs;
    private List<String> reasons;
    private String summaryMessage;

    public Long getDriveId() {
        return driveId;
    }

    public void setDriveId(Long driveId) {
        this.driveId = driveId;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public boolean isAlreadyApplied() {
        return alreadyApplied;
    }

    public void setAlreadyApplied(boolean alreadyApplied) {
        this.alreadyApplied = alreadyApplied;
    }

    public String getStudentDepartment() {
        return studentDepartment;
    }

    public void setStudentDepartment(String studentDepartment) {
        this.studentDepartment = studentDepartment;
    }

    public Integer getStudentSemester() {
        return studentSemester;
    }

    public void setStudentSemester(Integer studentSemester) {
        this.studentSemester = studentSemester;
    }

    public Double getStudentComputedCgpa() {
        return studentComputedCgpa;
    }

    public void setStudentComputedCgpa(Double studentComputedCgpa) {
        this.studentComputedCgpa = studentComputedCgpa;
    }

    public int getStudentActiveBacklogs() {
        return studentActiveBacklogs;
    }

    public void setStudentActiveBacklogs(int studentActiveBacklogs) {
        this.studentActiveBacklogs = studentActiveBacklogs;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public void setReasons(List<String> reasons) {
        this.reasons = reasons;
    }

    public String getSummaryMessage() {
        return summaryMessage;
    }

    public void setSummaryMessage(String summaryMessage) {
        this.summaryMessage = summaryMessage;
    }
}
