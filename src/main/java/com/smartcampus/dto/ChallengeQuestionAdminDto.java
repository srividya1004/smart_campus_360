package com.smartcampus.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ChallengeQuestionAdminDto {

    private Long id;
    private Long challengeId;
    private Integer questionOrder;

    @NotBlank(message = "Question prompt is required")
    @Size(max = 1500, message = "Prompt must be at most 1500 characters")
    private String prompt;

    @Size(max = 2000, message = "Code snippet must be at most 2000 characters")
    private String codeSnippet;

    @Size(max = 500, message = "Sample input must be at most 500 characters")
    private String sampleInput;

    @Size(max = 500, message = "Expected output hint must be at most 500 characters")
    private String expectedOutputHint;

    @Size(max = 400, message = "Option A must be at most 400 characters")
    private String optionA;

    @Size(max = 400, message = "Option B must be at most 400 characters")
    private String optionB;

    @Size(max = 400, message = "Option C must be at most 400 characters")
    private String optionC;

    @Size(max = 400, message = "Option D must be at most 400 characters")
    private String optionD;

    @Pattern(regexp = "^[ABCD]$", message = "Correct option must be A, B, C, or D")
    private String correctOption;

    @Size(max = 500, message = "Expected text answer must be at most 500 characters")
    private String expectedTextAnswer;

    @NotBlank(message = "Explanation is required")
    @Size(max = 1000, message = "Explanation must be at most 1000 characters")
    private String explanation;

    @NotNull(message = "Points are required")
    @Min(value = 1, message = "Points must be at least 1")
    @Max(value = 100, message = "Points must be at most 100")
    private Integer points = 10;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(Long challengeId) {
        this.challengeId = challengeId;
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
