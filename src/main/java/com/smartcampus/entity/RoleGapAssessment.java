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

import java.time.Instant;

@Entity
@Table(name = "role_gap_assessments")
public class RoleGapAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_role", nullable = false, length = 60)
    private TargetJobRole targetRole;

    @Column(name = "target_role_label", nullable = false, length = 100)
    private String targetRoleLabel;

    @Column(name = "overall_readiness_score", nullable = false)
    private Double overallReadinessScore;

    @Column(name = "total_questions", nullable = false)
    private Integer totalQuestions;

    @Column(name = "correct_answers", nullable = false)
    private Integer correctAnswers;

    @Column(name = "strong_areas_summary", length = 1000)
    private String strongAreasSummary;

    @Column(name = "improvement_areas_summary", length = 1000)
    private String improvementAreasSummary;

    @Column(name = "skill_breakdown_json", nullable = false, columnDefinition = "TEXT")
    private String skillBreakdownJson;

    @Column(name = "recommendations_json", nullable = false, columnDefinition = "TEXT")
    private String recommendationsJson;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    public Long getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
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

    public Double getOverallReadinessScore() {
        return overallReadinessScore;
    }

    public void setOverallReadinessScore(Double overallReadinessScore) {
        this.overallReadinessScore = overallReadinessScore;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(Integer totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public Integer getCorrectAnswers() {
        return correctAnswers;
    }

    public void setCorrectAnswers(Integer correctAnswers) {
        this.correctAnswers = correctAnswers;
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

    public String getSkillBreakdownJson() {
        return skillBreakdownJson;
    }

    public void setSkillBreakdownJson(String skillBreakdownJson) {
        this.skillBreakdownJson = skillBreakdownJson;
    }

    public String getRecommendationsJson() {
        return recommendationsJson;
    }

    public void setRecommendationsJson(String recommendationsJson) {
        this.recommendationsJson = recommendationsJson;
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(Instant assessedAt) {
        this.assessedAt = assessedAt;
    }
}
