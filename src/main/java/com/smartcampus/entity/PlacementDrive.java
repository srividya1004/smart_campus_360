package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "placement_drives")
public class PlacementDrive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private PlacementCompany company;

    @Column(name = "job_role", nullable = false, length = 150)
    private String jobRole;

    @Column(name = "job_description", length = 4000)
    private String jobDescription;

    @Column(name = "required_skills", length = 1000)
    private String requiredSkills;

    @Column(name = "soft_skills", length = 500)
    private String softSkills;

    @Column(name = "eligibility_criteria", nullable = false, length = 500)
    private String eligibilityCriteria;

    @Column(name = "minimum_cgpa", nullable = false)
    private Double minimumCgpa;

    @Column(name = "max_backlogs", nullable = false)
    private Integer maxBacklogs = 0;

    @Column(name = "package_offered", length = 120)
    private String packageOffered;

    @Column(name = "job_location", length = 120)
    private String jobLocation;

    @Column(name = "job_type", length = 40)
    private String jobType;

    @Column(name = "openings")
    private Integer openings;

    @Column(name = "jd_file_name", length = 255)
    private String jdFileName;

    @Column(name = "jd_stored_path", length = 500)
    private String jdStoredPath;

    @Column(name = "jd_content_type", length = 120)
    private String jdContentType;

    @Column(name = "jd_file_size")
    private Long jdFileSize;

    @Column(name = "eligible_department", nullable = false, length = 100)
    private String eligibleDepartment;

    @Column(name = "eligible_departments", length = 500)
    private String eligibleDepartments;

    @Column(name = "eligible_semester", nullable = false)
    private Integer eligibleSemester;

    @Column(name = "eligible_semesters", length = 100)
    private String eligibleSemesters;

    @Column(name = "application_deadline", nullable = false)
    private LocalDate applicationDeadline;

    @Column(name = "drive_date", nullable = false)
    private LocalDate driveDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DriveStatus status = DriveStatus.OPEN;

    public PlacementDrive() {
    }

    public Long getId() {
        return id;
    }

    public PlacementCompany getCompany() {
        return company;
    }

    public void setCompany(PlacementCompany company) {
        this.company = company;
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

    public String getJdFileName() {
        return jdFileName;
    }

    public void setJdFileName(String jdFileName) {
        this.jdFileName = jdFileName;
    }

    public String getJdStoredPath() {
        return jdStoredPath;
    }

    public void setJdStoredPath(String jdStoredPath) {
        this.jdStoredPath = jdStoredPath;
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
}
