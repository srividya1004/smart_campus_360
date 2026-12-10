package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "learning_resources")
public class LearningResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "skill_category", nullable = false, length = 40)
    private SkillCategory skillCategory;

    @Column(name = "skill_topic", nullable = false, length = 100)
    private String skillTopic;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 100)
    private String platform;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 30)
    private ResourceType resourceType;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_level", nullable = false, length = 20)
    private SkillLevelLabel targetLevel;

    @Column(nullable = false, length = 500)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "cost_type", nullable = false, length = 20)
    private ResourceCostType costType = ResourceCostType.UNSPECIFIED;

    @Column(name = "practice_exercise", length = 500)
    private String practiceExercise;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "verified_starter", nullable = false)
    private boolean verifiedStarter = false;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    public LearningResource() {
    }

    public Long getId() {
        return id;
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

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
}
