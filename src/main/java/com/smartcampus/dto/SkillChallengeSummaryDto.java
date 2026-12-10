package com.smartcampus.dto;

import com.smartcampus.entity.ChallengeType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class SkillChallengeSummaryDto {

    private Long id;

    @NotBlank(message = "Challenge title is required")
    @Size(max = 180, message = "Title must be at most 180 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;

    @NotNull(message = "Challenge type is required")
    private ChallengeType challengeType;

    @NotNull(message = "Skill category is required")
    private SkillCategory skillCategory;

    @NotBlank(message = "Skill topic is required")
    @Size(max = 100, message = "Skill topic must be at most 100 characters")
    private String skillTopic;

    @NotNull(message = "Difficulty is required")
    private SkillLevelLabel difficulty;

    @NotNull(message = "XP reward is required")
    @Min(value = 10, message = "XP reward must be at least 10")
    @Max(value = 200, message = "XP reward must be at most 200")
    private Integer xpReward;

    @Min(value = 1, message = "Time limit must be at least 1 minute")
    @Max(value = 120, message = "Time limit must be at most 120 minutes")
    private Integer timeLimitMinutes;

    private boolean dailyChallenge;
    private boolean active = true;
    private long questionCount;
    private String createdBy;
    private LocalDate createdDate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ChallengeType getChallengeType() {
        return challengeType;
    }

    public void setChallengeType(ChallengeType challengeType) {
        this.challengeType = challengeType;
    }

    public SkillCategory getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(SkillCategory skillCategory) {
        this.skillCategory = skillCategory;
    }

    public String getSkillTopic() {
        return skillTopic;
    }

    public void setSkillTopic(String skillTopic) {
        this.skillTopic = skillTopic;
    }

    public SkillLevelLabel getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(SkillLevelLabel difficulty) {
        this.difficulty = difficulty;
    }

    public Integer getXpReward() {
        return xpReward;
    }

    public void setXpReward(Integer xpReward) {
        this.xpReward = xpReward;
    }

    public Integer getTimeLimitMinutes() {
        return timeLimitMinutes;
    }

    public void setTimeLimitMinutes(Integer timeLimitMinutes) {
        this.timeLimitMinutes = timeLimitMinutes;
    }

    public boolean isDailyChallenge() {
        return dailyChallenge;
    }

    public void setDailyChallenge(boolean dailyChallenge) {
        this.dailyChallenge = dailyChallenge;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(long questionCount) {
        this.questionCount = questionCount;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDate getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDate createdDate) {
        this.createdDate = createdDate;
    }
}
