package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "role_gap_assessment_answers")
public class RoleGapAssessmentAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private RoleGapAssessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private RoleAssessmentQuestion question;

    @Column(name = "skill_name", nullable = false, length = 100)
    private String skillName;

    @Column(name = "selected_option", length = 1)
    private String selectedOption;

    @Column(nullable = false)
    private boolean correct;

    public Long getId() {
        return id;
    }

    public RoleGapAssessment getAssessment() {
        return assessment;
    }

    public void setAssessment(RoleGapAssessment assessment) {
        this.assessment = assessment;
    }

    public RoleAssessmentQuestion getQuestion() {
        return question;
    }

    public void setQuestion(RoleAssessmentQuestion question) {
        this.question = question;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public String getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(String selectedOption) {
        this.selectedOption = selectedOption;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }
}
