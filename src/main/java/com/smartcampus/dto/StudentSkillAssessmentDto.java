package com.smartcampus.dto;

import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class StudentSkillAssessmentDto {

    private Long id;
    private Long studentId;
    private String studentName;
    private String studentRollNumber;

    @NotNull(message = "Skill category is required")
    private SkillCategory skillCategory;

    @NotBlank(message = "Skill name is required")
    @Size(max = 100, message = "Skill name must be at most 100 characters")
    private String skillName;

    @NotNull(message = "Proficiency level is required")
    @Min(value = 1, message = "Proficiency level must be between 1 and 5")
    @Max(value = 5, message = "Proficiency level must be between 1 and 5")
    private Integer proficiencyLevel;

    private SkillLevelLabel proficiencyLabel;

    @Size(max = 500, message = "Notes must be at most 500 characters")
    private String notes;

    private LocalDate lastAssessedDate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentRollNumber() {
        return studentRollNumber;
    }

    public void setStudentRollNumber(String studentRollNumber) {
        this.studentRollNumber = studentRollNumber;
    }

    public SkillCategory getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(SkillCategory skillCategory) {
        this.skillCategory = skillCategory;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public Integer getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(Integer proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }

    public SkillLevelLabel getProficiencyLabel() {
        return proficiencyLabel;
    }

    public void setProficiencyLabel(SkillLevelLabel proficiencyLabel) {
        this.proficiencyLabel = proficiencyLabel;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDate getLastAssessedDate() {
        return lastAssessedDate;
    }

    public void setLastAssessedDate(LocalDate lastAssessedDate) {
        this.lastAssessedDate = lastAssessedDate;
    }
}
