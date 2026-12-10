package com.smartcampus.dto;

import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.SkillCategory;

public class SkillGapItemDto {

    private Long requirementId;
    private SkillCategory skillCategory;
    private String skillName;
    private boolean mandatory;
    private int currentLevel;
    private int requiredLevel;
    private int gapPoints;
    private double fulfillmentPercentage;
    private boolean met;
    private boolean missingAssessment;
    private GapSeverity severity;
    private String recommendation;

    public Long getRequirementId() {
        return requirementId;
    }

    public void setRequirementId(Long requirementId) {
        this.requirementId = requirementId;
    }

    public SkillCategory getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(SkillCategory skillCategory) {
        this.skillCategory = skillCategory;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public boolean isMandatory() {
        return mandatory;
    }

    public void setMandatory(boolean mandatory) {
        this.mandatory = mandatory;
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public void setCurrentLevel(int currentLevel) {
        this.currentLevel = currentLevel;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public void setRequiredLevel(int requiredLevel) {
        this.requiredLevel = requiredLevel;
    }

    public int getGapPoints() {
        return gapPoints;
    }

    public void setGapPoints(int gapPoints) {
        this.gapPoints = gapPoints;
    }

    public double getFulfillmentPercentage() {
        return fulfillmentPercentage;
    }

    public void setFulfillmentPercentage(double fulfillmentPercentage) {
        this.fulfillmentPercentage = fulfillmentPercentage;
    }

    public boolean isMet() {
        return met;
    }

    public void setMet(boolean met) {
        this.met = met;
    }

    public boolean isMissingAssessment() {
        return missingAssessment;
    }

    public void setMissingAssessment(boolean missingAssessment) {
        this.missingAssessment = missingAssessment;
    }

    public GapSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(GapSeverity severity) {
        this.severity = severity;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }
}
