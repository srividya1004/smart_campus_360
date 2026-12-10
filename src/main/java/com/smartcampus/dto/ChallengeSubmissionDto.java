package com.smartcampus.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class ChallengeSubmissionDto {

    @NotEmpty(message = "At least one answer must be submitted")
    @Valid
    private List<ChallengeAnswerItemDto> answers;

    @Min(value = 0, message = "Time taken cannot be negative")
    private Integer timeTakenSeconds;

    public List<ChallengeAnswerItemDto> getAnswers() {
        return answers;
    }

    public void setAnswers(List<ChallengeAnswerItemDto> answers) {
        this.answers = answers;
    }

    public Integer getTimeTakenSeconds() {
        return timeTakenSeconds;
    }

    public void setTimeTakenSeconds(Integer timeTakenSeconds) {
        this.timeTakenSeconds = timeTakenSeconds;
    }
}
