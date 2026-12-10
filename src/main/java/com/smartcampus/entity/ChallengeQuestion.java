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
@Table(name = "challenge_questions")
public class ChallengeQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private SkillChallenge challenge;

    @Column(name = "question_order", nullable = false)
    private Integer questionOrder;

    @Column(nullable = false, length = 1500)
    private String prompt;

    @Column(name = "code_snippet", length = 2000)
    private String codeSnippet;

    @Column(name = "sample_input", length = 500)
    private String sampleInput;

    @Column(name = "expected_output_hint", length = 500)
    private String expectedOutputHint;

    @Column(name = "option_a", length = 400)
    private String optionA;

    @Column(name = "option_b", length = 400)
    private String optionB;

    @Column(name = "option_c", length = 400)
    private String optionC;

    @Column(name = "option_d", length = 400)
    private String optionD;

    @Column(name = "correct_option", length = 1)
    private String correctOption;

    @Column(name = "expected_text_answer", length = 500)
    private String expectedTextAnswer;

    @Column(nullable = false, length = 1000)
    private String explanation;

    @Column(nullable = false)
    private Integer points = 10;

    public ChallengeQuestion() {
    }

    public Long getId() {
        return id;
    }

    public SkillChallenge getChallenge() {
        return challenge;
    }

    public void setChallenge(SkillChallenge challenge) {
        this.challenge = challenge;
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

    public String getCodeSnippet() {
        return codeSnippet;
    }

    public void setCodeSnippet(String codeSnippet) {
        this.codeSnippet = codeSnippet;
    }

    public String getSampleInput() {
        return sampleInput;
    }

    public void setSampleInput(String sampleInput) {
        this.sampleInput = sampleInput;
    }

    public String getExpectedOutputHint() {
        return expectedOutputHint;
    }

    public void setExpectedOutputHint(String expectedOutputHint) {
        this.expectedOutputHint = expectedOutputHint;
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

    public String getExpectedTextAnswer() {
        return expectedTextAnswer;
    }

    public void setExpectedTextAnswer(String expectedTextAnswer) {
        this.expectedTextAnswer = expectedTextAnswer;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }
}
