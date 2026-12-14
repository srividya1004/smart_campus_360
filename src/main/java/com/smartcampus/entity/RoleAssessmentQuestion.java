package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "role_assessment_questions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_role_question_order", columnNames = {"target_role", "question_order"})
        }
)
public class RoleAssessmentQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_role", nullable = false, length = 60)
    private TargetJobRole targetRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "skill_category", nullable = false, length = 60)
    private SkillCategory skillCategory;

    @Column(name = "skill_name", nullable = false, length = 100)
    private String skillName;

    @Column(name = "expected_level", nullable = false)
    private Integer expectedLevel;

    @Column(name = "question_order", nullable = false)
    private Integer questionOrder;

    @Column(nullable = false, length = 1500)
    private String prompt;

    @Column(name = "option_a", nullable = false, length = 400)
    private String optionA;

    @Column(name = "option_b", nullable = false, length = 400)
    private String optionB;

    @Column(name = "option_c", nullable = false, length = 400)
    private String optionC;

    @Column(name = "option_d", nullable = false, length = 400)
    private String optionD;

    @Column(name = "correct_option", nullable = false, length = 1)
    private String correctOption;

    @Column(nullable = false, length = 1000)
    private String explanation;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() {
        return id;
    }

    public TargetJobRole getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(TargetJobRole targetRole) {
        this.targetRole = targetRole;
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

    public Integer getExpectedLevel() {
        return expectedLevel;
    }

    public void setExpectedLevel(Integer expectedLevel) {
        this.expectedLevel = expectedLevel;
    }

    public Integer getQuestionOrder() {
        return questionOrder;
    }

    public void setQuestionOrder(Integer questionOrder) {
        this.questionOrder = questionOrder;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public String getOptionA() {
        return optionA;
    }

    public void setOptionA(String optionA) {
        this.optionA = optionA;
    }

    public String getOptionB() {
        return optionB;
    }

    public void setOptionB(String optionB) {
        this.optionB = optionB;
    }

    public String getOptionC() {
        return optionC;
    }

    public void setOptionC(String optionC) {
        this.optionC = optionC;
    }

    public String getOptionD() {
        return optionD;
    }

    public void setOptionD(String optionD) {
        this.optionD = optionD;
    }

    public String getCorrectOption() {
        return correctOption;
    }

    public void setCorrectOption(String correctOption) {
        this.correctOption = correctOption;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
