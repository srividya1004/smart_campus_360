package com.smartcampus.dto;

import com.smartcampus.entity.TargetJobRole;

import java.time.Instant;

public class RoleGapHistorySummaryDto {

    private Long assessmentId;
    private TargetJobRole targetRole;
    private String targetRoleLabel;
    private double overallReadinessScore;
    private int correctAnswers;
    private int totalQuestions;
    private String strongAreasSummary;
    private String improvementAreasSummary;
    private Instant assessedAt;

    public Long getAssessmentId() {
        return assessmentId;
    }

    public void setAssessmentId(Long assessmentId) {
        this.assessmentId = assessmentId;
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

    public double getOverallReadinessScore() {
        return overallReadinessScore;
    }

    public void setOverallReadinessScore(double overallReadinessScore) {
        this.overallReadinessScore = overallReadinessScore;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public void setCorrectAnswers(int correctAnswers) {
        this.correctAnswers = correctAnswers;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public String getStrongAreasSummary() {
        return strongAreasSummary;
    }

    public void setStrongAreasSummary(String strongAreasSummary) {
        this.strongAreasSummary = strongAreasSummary;
    }

    public String getImprovementAreasSummary() {
        return improvementAreasSummary;
    }

    public void setImprovementAreasSummary(String improvementAreasSummary) {
        this.improvementAreasSummary = improvementAreasSummary;
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(Instant assessedAt) {
        this.assessedAt = assessedAt;
    }
}
