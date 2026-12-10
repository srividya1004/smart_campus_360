package com.smartcampus.dto;

import com.smartcampus.entity.SkillLevelLabel;

public class PersonalizedChallengeDto {

    private SkillChallengeSummaryDto challenge;
    private SkillLevelLabel suggestedDifficulty;
    private String recommendationReason;
    private int priorityScore;

    public SkillChallengeSummaryDto getChallenge() {
        return challenge;
    }

    public void setChallenge(SkillChallengeSummaryDto challenge) {
        this.challenge = challenge;
    }

    public SkillLevelLabel getSuggestedDifficulty() {
        return suggestedDifficulty;
    }

    public void setSuggestedDifficulty(SkillLevelLabel suggestedDifficulty) {
        this.suggestedDifficulty = suggestedDifficulty;
    }

    public String getRecommendationReason() {
        return recommendationReason;
    }

    public void setRecommendationReason(String recommendationReason) {
        this.recommendationReason = recommendationReason;
    }

    public int getPriorityScore() {
        return priorityScore;
    }

    public void setPriorityScore(int priorityScore) {
        this.priorityScore = priorityScore;
    }
}
