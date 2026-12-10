package com.smartcampus.dto;

import com.smartcampus.entity.ResourceCostType;
import com.smartcampus.entity.ResourceType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class LearningResourceDto {

    private Long id;

    @NotNull(message = "Skill category is required")
    private SkillCategory skillCategory;

    @NotBlank(message = "Skill topic is required")
    @Size(max = 100, message = "Skill topic must be at most 100 characters")
    private String skillTopic;

    @NotBlank(message = "Resource title is required")
    @Size(max = 180, message = "Title must be at most 180 characters")
    private String title;

    @NotBlank(message = "Learning platform is required")
    @Size(max = 100, message = "Platform must be at most 100 characters")
    private String platform;

    @NotBlank(message = "Description is required")
    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;

    @NotNull(message = "Resource type is required")
    private ResourceType resourceType;

    @NotNull(message = "Target level is required")
    private SkillLevelLabel targetLevel;

    @NotBlank(message = "Direct URL is required")
    @Size(max = 500, message = "URL must be at most 500 characters")
    @Pattern(regexp = "^https?://.+", message = "URL must start with http:// or https://")
    private String url;

    @NotNull(message = "Cost type is required")
    private ResourceCostType costType = ResourceCostType.UNSPECIFIED;

    @Size(max = 500, message = "Practice exercise must be at most 500 characters")
    private String practiceExercise;

    private boolean active = true;
    private boolean verifiedStarter;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public void setResourceType(ResourceType resourceType) {
        this.resourceType = resourceType;
    }

    public SkillLevelLabel getTargetLevel() {
        return targetLevel;
    }

    public void setTargetLevel(SkillLevelLabel targetLevel) {
        this.targetLevel = targetLevel;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public ResourceCostType getCostType() {
        return costType;
    }

    public void setCostType(ResourceCostType costType) {
        this.costType = costType;
    }

    public String getPracticeExercise() {
        return practiceExercise;
    }

    public void setPracticeExercise(String practiceExercise) {
        this.practiceExercise = practiceExercise;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isVerifiedStarter() {
        return verifiedStarter;
    }

    public void setVerifiedStarter(boolean verifiedStarter) {
        this.verifiedStarter = verifiedStarter;
    }
}
