package com.smartcampus.dto;

import java.util.List;

public class ChallengeDetailStudentDto {

    private SkillChallengeSummaryDto challenge;
    private List<ChallengeQuestionStudentDto> questions;

    public SkillChallengeSummaryDto getChallenge() {
        return challenge;
    }

    public void setChallenge(SkillChallengeSummaryDto challenge) {
        this.challenge = challenge;
    }

    public List<ChallengeQuestionStudentDto> getQuestions() {
        return questions;
    }

    public void setQuestions(List<ChallengeQuestionStudentDto> questions) {
        this.questions = questions;
    }
}
