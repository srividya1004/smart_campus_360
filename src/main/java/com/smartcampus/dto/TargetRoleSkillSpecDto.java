package com.smartcampus.dto;

import com.smartcampus.entity.SkillCategory;

public class TargetRoleSkillSpecDto {

    private String skillName;
    private SkillCategory skillCategory;
    private int expectedLevel;

    public TargetRoleSkillSpecDto() {
    }

    public TargetRoleSkillSpecDto(String skillName, SkillCategory skillCategory, int expectedLevel) {
        this.skillName = skillName;
        this.skillCategory = skillCategory;
        this.expectedLevel = expectedLevel;
    }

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
}
