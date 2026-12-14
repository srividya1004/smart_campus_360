package com.smartcampus.dto;

import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.SkillCategory;

public class RoleSkillBreakdownDto {

    private String skillName;
    private SkillCategory skillCategory;
    private int expectedLevel;
    private int currentLevel;
    private double scorePercentage;
    private double fulfillmentPercentage;
    private int gapPoints;
    private boolean met;
    private GapSeverity severity;
    private String recommendation;

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public SkillCategory getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(SkillCategory skillCategory) {
        this.skillCategory = skillCategory;
    }

    public int getExpectedLevel() {
        return expectedLevel;
    }

    public void setExpectedLevel(int expectedLevel) {
        this.expectedLevel = expectedLevel;
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public void setCurrentLevel(int currentLevel) {
        this.currentLevel = currentLevel;
    }

    public double getScorePercentage() {
        return scorePercentage;
    }

    public void setScorePercentage(double scorePercentage) {
        this.scorePercentage = scorePercentage;
    }

    public double getFulfillmentPercentage() {
        return fulfillmentPercentage;
    }

    public void setFulfillmentPercentage(double fulfillmentPercentage) {
        this.fulfillmentPercentage = fulfillmentPercentage;
    }

    public int getGapPoints() {
        return gapPoints;
    }

    public void setGapPoints(int gapPoints) {
        this.gapPoints = gapPoints;
    }

    public boolean isMet() {
        return met;
    }

    public void setMet(boolean met) {
        this.met = met;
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
