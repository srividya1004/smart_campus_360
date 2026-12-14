package com.smartcampus.dto;

import com.smartcampus.entity.SkillCategory;

import java.util.List;

public class ChallengeTopicGroupDto {

    private String topic;
    private SkillCategory skillCategory;
    private int challengeCount;
    private long questionCount;
    private int totalXpAvailable;
    private int attemptsCount;
    private double averageAccuracy;
    private int bestXpEarned;
    private List<SkillChallengeSummaryDto> challenges;

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public SkillCategory getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(SkillCategory skillCategory) {
        this.skillCategory = skillCategory;
    }

    public int getChallengeCount() {
        return challengeCount;
    }

    public void setChallengeCount(int challengeCount) {
        this.challengeCount = challengeCount;
    }

    public long getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(long questionCount) {
        this.questionCount = questionCount;
    }

    public int getTotalXpAvailable() {
        return totalXpAvailable;
    }

    public void setTotalXpAvailable(int totalXpAvailable) {
        this.totalXpAvailable = totalXpAvailable;
    }

    public int getAttemptsCount() {
        return attemptsCount;
    }

    public void setAttemptsCount(int attemptsCount) {
        this.attemptsCount = attemptsCount;
    }

    public double getAverageAccuracy() {
        return averageAccuracy;
    }

    public void setAverageAccuracy(double averageAccuracy) {
        this.averageAccuracy = averageAccuracy;
    }

    public int getBestXpEarned() {
        return bestXpEarned;
    }

    public void setBestXpEarned(int bestXpEarned) {
        this.bestXpEarned = bestXpEarned;
    }

    public List<SkillChallengeSummaryDto> getChallenges() {
        return challenges;
    }

    public void setChallenges(List<SkillChallengeSummaryDto> challenges) {
        this.challenges = challenges;
    }
}
