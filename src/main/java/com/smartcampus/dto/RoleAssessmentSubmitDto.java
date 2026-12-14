package com.smartcampus.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class RoleAssessmentSubmitDto {

    @NotEmpty(message = "At least one answer is required")
    @Valid
    private List<RoleAssessmentAnswerInputDto> answers;

    public List<RoleAssessmentAnswerInputDto> getAnswers() {
        return answers;
    }

    public void setAnswers(List<RoleAssessmentAnswerInputDto> answers) {
        this.answers = answers;
    }
}
