package com.smartcampus.dto;

import com.smartcampus.entity.GapSeverity;
import com.smartcampus.entity.LearningProgressStatus;
import com.smartcampus.entity.ResourceCostType;
import com.smartcampus.entity.ResourceType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;

import java.time.LocalDate;

public class RecommendedResourceDto {

    private Long resourceId;
    private SkillCategory skillCategory;
    private String skillTopic;
    private String targetSkillName;
    private GapSeverity gapSeverity;
    private int priorityRank;
    private String title;
    private String platform;
    private String description;
    private ResourceType resourceType;
    private SkillLevelLabel targetLevel;
    private String url;
    private ResourceCostType costType;
    private String practiceExercise;
    private LearningProgressStatus progressStatus;
    private LocalDate updatedDate;
    private String matchReason;

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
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

    public String getTargetSkillName() {
        return targetSkillName;
    }

    public void setTargetSkillName(String targetSkillName) {
        this.targetSkillName = targetSkillName;
    }

    public GapSeverity getGapSeverity() {
        return gapSeverity;
    }

    public void setGapSeverity(GapSeverity gapSeverity) {
        this.gapSeverity = gapSeverity;
    }

    public int getPriorityRank() {
        return priorityRank;
    }

    public void setPriorityRank(int priorityRank) {
        this.priorityRank = priorityRank;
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

    public LearningProgressStatus getProgressStatus() {
        return progressStatus;
    }

    public void setProgressStatus(LearningProgressStatus progressStatus) {
        this.progressStatus = progressStatus;
    }

    public LocalDate getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDate updatedDate) {
        this.updatedDate = updatedDate;
    }

    public String getMatchReason() {
        return matchReason;
    }

    public void setMatchReason(String matchReason) {
        this.matchReason = matchReason;
    }
}
