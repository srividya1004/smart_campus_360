package com.smartcampus.dto;

import java.util.List;

public class PlacementGapAnalysisDto {

    private Long driveId;
    private String companyName;
    private String jobRole;
    private Long studentId;
    private String studentName;
    private String studentRollNumber;

    private boolean requirementsAvailable;
    private boolean studentAssessmentsAvailable;
    private int totalRequiredSkills;
    private int metSkillsCount;
    private int gapSkillsCount;
    private int missingSkillsCount;
    private Double readinessPercentage;
    private String readinessExplanation;

    private List<SkillGapItemDto> skillGaps;
    private List<String> missingSkills;
    private List<String> improvementActions;
    private List<RecommendedResourceDto> recommendedResources;

    public Long getDriveId() {
        return driveId;
    }

    public void setDriveId(Long driveId) {
        this.driveId = driveId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getJobRole() {
        return jobRole;
    }

    public void setJobRole(String jobRole) {
        this.jobRole = jobRole;
    }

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

    public String getStudentRollNumber() {
        return studentRollNumber;
    }

    public void setStudentRollNumber(String studentRollNumber) {
        this.studentRollNumber = studentRollNumber;
    }

    public boolean isRequirementsAvailable() {
        return requirementsAvailable;
    }

    public void setRequirementsAvailable(boolean requirementsAvailable) {
        this.requirementsAvailable = requirementsAvailable;
    }

    public boolean isStudentAssessmentsAvailable() {
        return studentAssessmentsAvailable;
    }

    public void setStudentAssessmentsAvailable(boolean studentAssessmentsAvailable) {
        this.studentAssessmentsAvailable = studentAssessmentsAvailable;
    }

    public int getTotalRequiredSkills() {
        return totalRequiredSkills;
    }

    public void setTotalRequiredSkills(int totalRequiredSkills) {
        this.totalRequiredSkills = totalRequiredSkills;
    }

    public int getMetSkillsCount() {
        return metSkillsCount;
    }

    public void setMetSkillsCount(int metSkillsCount) {
        this.metSkillsCount = metSkillsCount;
    }

    public int getGapSkillsCount() {
        return gapSkillsCount;
    }

    public void setGapSkillsCount(int gapSkillsCount) {
        this.gapSkillsCount = gapSkillsCount;
    }

    public int getMissingSkillsCount() {
        return missingSkillsCount;
    }

    public void setMissingSkillsCount(int missingSkillsCount) {
        this.missingSkillsCount = missingSkillsCount;
    }

    public Double getReadinessPercentage() {
        return readinessPercentage;
    }

    public void setReadinessPercentage(Double readinessPercentage) {
        this.readinessPercentage = readinessPercentage;
    }

    public String getReadinessExplanation() {
        return readinessExplanation;
    }

    public void setReadinessExplanation(String readinessExplanation) {
        this.readinessExplanation = readinessExplanation;
    }

    public List<SkillGapItemDto> getSkillGaps() {
        return skillGaps;
    }

    public void setSkillGaps(List<SkillGapItemDto> skillGaps) {
        this.skillGaps = skillGaps;
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills;
    }

    public List<String> getImprovementActions() {
        return improvementActions;
    }

    public void setImprovementActions(List<String> improvementActions) {
        this.improvementActions = improvementActions;
    }

    public List<RecommendedResourceDto> getRecommendedResources() {
        return recommendedResources;
    }

    public void setRecommendedResources(List<RecommendedResourceDto> recommendedResources) {
        this.recommendedResources = recommendedResources;
    }
}
