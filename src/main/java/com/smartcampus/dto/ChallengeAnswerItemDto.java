package com.smartcampus.dto;

import jakarta.validation.constraints.NotNull;

public class ChallengeAnswerItemDto {

    @NotNull(message = "Question id is required")
    private Long questionId;

    private String selectedOption;
    private String textAnswer;

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public String getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(String selectedOption) {
        this.selectedOption = selectedOption;
    }

    public String getTextAnswer() {
        return textAnswer;
    }

    public void setTextAnswer(String textAnswer) {
        this.textAnswer = textAnswer;
    }
}
