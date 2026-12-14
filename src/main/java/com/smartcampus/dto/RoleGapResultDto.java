package com.smartcampus.dto;

import com.smartcampus.entity.TargetJobRole;

import java.time.Instant;
import java.util.List;

public class RoleGapResultDto {

    private Long assessmentId;
    private Long studentId;
    private String studentName;
    private String studentRollNumber;
    private TargetJobRole targetRole;
    private String targetRoleLabel;
    private Instant assessedAt;
    private double overallReadinessScore;
    private int totalQuestions;
    private int correctAnswers;
    private String readinessExplanation;
    private List<RoleSkillBreakdownDto> skillBreakdown;
    private List<String> strongAreas;
    private List<String> improvementAreas;
    private List<String> recommendations;
    private List<RecommendedResourceDto> recommendedResources;
    private List<RoleQuestionFeedbackDto> answerFeedback;

    public Long getAssessmentId() {
        return assessmentId;
    }

    public void setAssessmentId(Long assessmentId) {
        this.assessmentId = assessmentId;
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

    public TargetJobRole getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(TargetJobRole targetRole) {
        this.targetRole = targetRole;
    }

    public String getTargetRoleLabel() {
        return targetRoleLabel;
    }

    public void setTargetRoleLabel(String targetRoleLabel) {
        this.targetRoleLabel = targetRoleLabel;
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(Instant assessedAt) {
        this.assessedAt = assessedAt;
    }

    public double getOverallReadinessScore() {
        return overallReadinessScore;
    }

    public void setOverallReadinessScore(double overallReadinessScore) {
        this.overallReadinessScore = overallReadinessScore;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public void setCorrectAnswers(int correctAnswers) {
        this.correctAnswers = correctAnswers;
    }

    public String getReadinessExplanation() {
        return readinessExplanation;
    }

    public void setReadinessExplanation(String readinessExplanation) {
        this.readinessExplanation = readinessExplanation;
    }

    public List<RoleSkillBreakdownDto> getSkillBreakdown() {
        return skillBreakdown;
    }

    public void setSkillBreakdown(List<RoleSkillBreakdownDto> skillBreakdown) {
        this.skillBreakdown = skillBreakdown;
    }

    public List<String> getStrongAreas() {
        return strongAreas;
    }

    public void setStrongAreas(List<String> strongAreas) {
        this.strongAreas = strongAreas;
    }

    public List<String> getImprovementAreas() {
        return improvementAreas;
    }

    public void setImprovementAreas(List<String> improvementAreas) {
        this.improvementAreas = improvementAreas;
    }

    public List<String> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<String> recommendations) {
        this.recommendations = recommendations;
    }

    public List<RecommendedResourceDto> getRecommendedResources() {
        return recommendedResources;
    }

    public void setRecommendedResources(List<RecommendedResourceDto> recommendedResources) {
        this.recommendedResources = recommendedResources;
    }

    public List<RoleQuestionFeedbackDto> getAnswerFeedback() {
        return answerFeedback;
    }

    public void setAnswerFeedback(List<RoleQuestionFeedbackDto> answerFeedback) {
        this.answerFeedback = answerFeedback;
    }
}
