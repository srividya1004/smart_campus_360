package com.smartcampus.dto;

import java.time.LocalDate;

public class StudentBadgeDto {

    private String badgeCode;
    private String badgeName;
    private String description;
    private LocalDate earnedDate;

    public StudentBadgeDto() {
    }

    public StudentBadgeDto(String badgeCode, String badgeName, String description, LocalDate earnedDate) {
        this.badgeCode = badgeCode;
        this.badgeName = badgeName;
        this.description = description;
        this.earnedDate = earnedDate;
    }

    public String getBadgeCode() {
        return badgeCode;
    }

    public void setBadgeCode(String badgeCode) {
        this.badgeCode = badgeCode;
    }

    public String getBadgeName() {
        return badgeName;
    }

    public void setBadgeName(String badgeName) {
        this.badgeName = badgeName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getEarnedDate() {
        return earnedDate;
    }

    public void setEarnedDate(LocalDate earnedDate) {
        this.earnedDate = earnedDate;
    }
}
