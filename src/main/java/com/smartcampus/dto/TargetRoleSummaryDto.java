package com.smartcampus.dto;

import com.smartcampus.entity.TargetJobRole;

import java.util.List;

public class TargetRoleSummaryDto {

    private TargetJobRole role;
    private String displayName;
    private String description;
    private int questionCount;
    private List<TargetRoleSkillSpecDto> expectedSkills;

    public TargetJobRole getRole() {
        return role;
    }

    public void setRole(TargetJobRole role) {
        this.role = role;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(int questionCount) {
        this.questionCount = questionCount;
    }

    public List<TargetRoleSkillSpecDto> getExpectedSkills() {
        return expectedSkills;
    }

    public void setExpectedSkills(List<TargetRoleSkillSpecDto> expectedSkills) {
        this.expectedSkills = expectedSkills;
    }
}
