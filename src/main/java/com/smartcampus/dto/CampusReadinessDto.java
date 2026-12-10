package com.smartcampus.dto;

import java.util.List;

public class CampusReadinessDto {

    private Double normalizedScore;
    private double rawPointsEarned;
    private double rawPointsPossible;
    private String explanation;
    private List<ReadinessCategoryDto> categories;

    public Double getNormalizedScore() {
        return normalizedScore;
    }

    public void setNormalizedScore(Double normalizedScore) {
        this.normalizedScore = normalizedScore;
    }

    public double getRawPointsEarned() {
        return rawPointsEarned;
    }

    public void setRawPointsEarned(double rawPointsEarned) {
        this.rawPointsEarned = rawPointsEarned;
    }

    public double getRawPointsPossible() {
        return rawPointsPossible;
    }

    public void setRawPointsPossible(double rawPointsPossible) {
        this.rawPointsPossible = rawPointsPossible;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public List<ReadinessCategoryDto> getCategories() {
        return categories;
    }

    public void setCategories(List<ReadinessCategoryDto> categories) {
        this.categories = categories;
    }
}
