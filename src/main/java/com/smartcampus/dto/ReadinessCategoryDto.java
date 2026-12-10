package com.smartcampus.dto;

public class ReadinessCategoryDto {

    private String name;
    private double maxPoints;
    private Double earnedPoints;
    private boolean available;
    private String basis;

    public ReadinessCategoryDto() {
    }

    public ReadinessCategoryDto(String name, double maxPoints, Double earnedPoints, boolean available, String basis) {
        this.name = name;
        this.maxPoints = maxPoints;
        this.earnedPoints = earnedPoints;
        this.available = available;
        this.basis = basis;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getMaxPoints() {
        return maxPoints;
    }

    public void setMaxPoints(double maxPoints) {
        this.maxPoints = maxPoints;
    }

    public Double getEarnedPoints() {
        return earnedPoints;
    }

    public void setEarnedPoints(Double earnedPoints) {
        this.earnedPoints = earnedPoints;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getBasis() {
        return basis;
    }

    public void setBasis(String basis) {
        this.basis = basis;
    }
}
