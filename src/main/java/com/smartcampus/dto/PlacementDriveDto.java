package com.smartcampus.dto;

import com.smartcampus.entity.DriveStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class PlacementDriveDto {

    private Long id;

    @NotNull(message = "Company is required")
    private Long companyId;

    private String companyName;
    private String companyLocation;
    private String companyWebsite;
    private String companyDescription;
    private String companyLogoUrl;

    @NotBlank(message = "Job role is required")
    @Size(max = 150, message = "Job role must be at most 150 characters")
    private String jobRole;

    @Size(max = 4000, message = "Job description must be at most 4000 characters")
    private String jobDescription;

    @Size(max = 1000, message = "Required skills must be at most 1000 characters")
    private String requiredSkills;

    @Size(max = 500, message = "Soft skills must be at most 500 characters")
    private String softSkills;

    @NotBlank(message = "Eligibility criteria is required")
    @Size(max = 500, message = "Eligibility criteria must be at most 500 characters")
    private String eligibilityCriteria;

    @NotNull(message = "Minimum CGPA is required")
    @DecimalMin(value = "0.0", message = "Minimum CGPA cannot be negative")
    @DecimalMax(value = "10.0", message = "Minimum CGPA cannot exceed 10.0")
    private Double minimumCgpa;

    @Min(value = 0, message = "Max backlogs cannot be negative")
    @Max(value = 50, message = "Max backlogs cannot exceed 50")
    private Integer maxBacklogs = 0;

    @Size(max = 120, message = "Salary/package must be at most 120 characters")
    private String packageOffered;

    @Size(max = 120, message = "Job location must be at most 120 characters")
    private String jobLocation;

    @Size(max = 40, message = "Job type must be at most 40 characters")
    private String jobType;

    @Min(value = 1, message = "Openings must be at least 1")
    @Max(value = 10000, message = "Openings cannot exceed 10000")
    private Integer openings;

    @NotBlank(message = "Eligible department is required")
    @Size(max = 100, message = "Eligible department must be at most 100 characters")
    private String eligibleDepartment;

    @Size(max = 500, message = "Eligible departments list must be at most 500 characters")
    private String eligibleDepartments;

    @NotNull(message = "Eligible semester is required")
    @Min(value = 1, message = "Eligible semester must be at least 1")
    @Max(value = 12, message = "Eligible semester must be at most 12")
    private Integer eligibleSemester;

    @Size(max = 100, message = "Eligible semesters list must be at most 100 characters")
    private String eligibleSemesters;

    @NotNull(message = "Application deadline is required")
    private LocalDate applicationDeadline;

    @NotNull(message = "Drive date is required")
    private LocalDate driveDate;

    @NotNull(message = "Status is required")
    private DriveStatus status;

    private String jdFileName;
    private String jdContentType;
    private Long jdFileSize;
    private boolean hasJdDocument;

    private boolean alreadyApplied;
    private Boolean eligibleForStudent;
    private String eligibilityStatusMessage;
    private Double studentComputedCgpa;
    private Integer studentActiveBacklogs;
    private long applicantCount;
    private int notifiedStudentCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Long companyId) {
        this.companyId = companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getCompanyLocation() {
        return companyLocation;
    }

    public void setCompanyLocation(String companyLocation) {
        this.companyLocation = companyLocation;
    }

    public String getJobRole() {
        return jobRole;
    }

    public void setJobRole(String jobRole) {
        this.jobRole = jobRole;
    }

    public String getEligibilityCriteria() {
        return eligibilityCriteria;
    }

    public void setEligibilityCriteria(String eligibilityCriteria) {
        this.eligibilityCriteria = eligibilityCriteria;
    }

    public Double getMinimumCgpa() {
        return minimumCgpa;
    }

    public void setMinimumCgpa(Double minimumCgpa) {
        this.minimumCgpa = minimumCgpa;
    }

    public String getEligibleDepartment() {
        return eligibleDepartment;
    }

    public void setEligibleDepartment(String eligibleDepartment) {
        this.eligibleDepartment = eligibleDepartment;
    }

    public Integer getEligibleSemester() {
        return eligibleSemester;
    }

    public void setEligibleSemester(Integer eligibleSemester) {
        this.eligibleSemester = eligibleSemester;
    }

    public LocalDate getApplicationDeadline() {
        return applicationDeadline;
    }

    public void setApplicationDeadline(LocalDate applicationDeadline) {
        this.applicationDeadline = applicationDeadline;
    }

    public LocalDate getDriveDate() {
        return driveDate;
    }

    public void setDriveDate(LocalDate driveDate) {
        this.driveDate = driveDate;
    }

    public DriveStatus getStatus() {
        return status;
    }

    public void setStatus(DriveStatus status) {
        this.status = status;
    }

    public boolean isAlreadyApplied() {
        return alreadyApplied;
    }

    public void setAlreadyApplied(boolean alreadyApplied) {
        this.alreadyApplied = alreadyApplied;
    }

    public String getCompanyWebsite() {
        return companyWebsite;
    }

    public void setCompanyWebsite(String companyWebsite) {
        this.companyWebsite = companyWebsite;
    }

    public String getCompanyDescription() {
        return companyDescription;
    }

    public void setCompanyDescription(String companyDescription) {
        this.companyDescription = companyDescription;
    }

    public String getCompanyLogoUrl() {
        return companyLogoUrl;
    }

    public void setCompanyLogoUrl(String companyLogoUrl) {
        this.companyLogoUrl = companyLogoUrl;
    }

    public String getJobDescription() {
        return jobDescription;
    }

    public void setJobDescription(String jobDescription) {
        this.jobDescription = jobDescription;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(String requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public String getSoftSkills() {
        return softSkills;
    }

    public void setSoftSkills(String softSkills) {
        this.softSkills = softSkills;
    }

    public Integer getMaxBacklogs() {
        return maxBacklogs;
    }

    public void setMaxBacklogs(Integer maxBacklogs) {
        this.maxBacklogs = maxBacklogs;
    }

    public String getPackageOffered() {
        return packageOffered;
    }

    public void setPackageOffered(String packageOffered) {
        this.packageOffered = packageOffered;
    }

    public String getJobLocation() {
        return jobLocation;
    }

    public void setJobLocation(String jobLocation) {
        this.jobLocation = jobLocation;
    }

    public String getJobType() {
        return jobType;
    }

    public void setJobType(String jobType) {
        this.jobType = jobType;
    }

    public Integer getOpenings() {
        return openings;
    }

    public void setOpenings(Integer openings) {
        this.openings = openings;
    }

    public String getEligibleDepartments() {
        return eligibleDepartments;
    }

    public void setEligibleDepartments(String eligibleDepartments) {
        this.eligibleDepartments = eligibleDepartments;
    }

    public String getEligibleSemesters() {
        return eligibleSemesters;
    }

    public void setEligibleSemesters(String eligibleSemesters) {
        this.eligibleSemesters = eligibleSemesters;
    }

    public String getJdFileName() {
        return jdFileName;
    }

    public void setJdFileName(String jdFileName) {
        this.jdFileName = jdFileName;
    }

    public String getJdContentType() {
        return jdContentType;
    }

    public void setJdContentType(String jdContentType) {
        this.jdContentType = jdContentType;
    }

    public Long getJdFileSize() {
        return jdFileSize;
    }

    public void setJdFileSize(Long jdFileSize) {
        this.jdFileSize = jdFileSize;
    }

    public boolean isHasJdDocument() {
        return hasJdDocument;
    }

    public void setHasJdDocument(boolean hasJdDocument) {
        this.hasJdDocument = hasJdDocument;
    }

    public Boolean getEligibleForStudent() {
        return eligibleForStudent;
    }

    public void setEligibleForStudent(Boolean eligibleForStudent) {
        this.eligibleForStudent = eligibleForStudent;
    }

    public String getEligibilityStatusMessage() {
        return eligibilityStatusMessage;
    }

    public void setEligibilityStatusMessage(String eligibilityStatusMessage) {
        this.eligibilityStatusMessage = eligibilityStatusMessage;
    }

    public Double getStudentComputedCgpa() {
        return studentComputedCgpa;
    }

    public void setStudentComputedCgpa(Double studentComputedCgpa) {
        this.studentComputedCgpa = studentComputedCgpa;
    }

    public Integer getStudentActiveBacklogs() {
        return studentActiveBacklogs;
    }

    public void setStudentActiveBacklogs(Integer studentActiveBacklogs) {
        this.studentActiveBacklogs = studentActiveBacklogs;
    }

    public long getApplicantCount() {
        return applicantCount;
    }

    public void setApplicantCount(long applicantCount) {
        this.applicantCount = applicantCount;
    }

    public int getNotifiedStudentCount() {
        return notifiedStudentCount;
    }

    public void setNotifiedStudentCount(int notifiedStudentCount) {
        this.notifiedStudentCount = notifiedStudentCount;
    }
}
