package com.smartcampus.dto;

import com.smartcampus.entity.SkillLevelLabel;

import java.util.List;

public class ChallengeDashboardDto {

    private Long studentId;
    private String studentName;
    private String studentRollNumber;
    private int totalXp;
    private int totalAttempts;
    private int passedChallengesCount;
    private double overallAccuracy;
    private SkillLevelLabel suggestedDifficulty;
    private SkillChallengeSummaryDto dailyChallenge;
    private List<StudentBadgeDto> badges;
    private List<TopicPerformanceDto> topicPerformances;
    private List<String> strengths;
    private List<String> weakTopics;
    private List<ChallengeAttemptDto> recentAttempts;

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentRollNumber() {
        return studentRollNumber;
    }

    public void setStudentRollNumber(String studentRollNumber) {
        this.studentRollNumber = studentRollNumber;
    }

    public int getTotalXp() {
        return totalXp;
    }

    public void setTotalXp(int totalXp) {
        this.totalXp = totalXp;
    }

    public int getTotalAttempts() {
        return totalAttempts;
    }

    public void setTotalAttempts(int totalAttempts) {
        this.totalAttempts = totalAttempts;
    }

    public int getPassedChallengesCount() {
        return passedChallengesCount;
    }

    public void setPassedChallengesCount(int passedChallengesCount) {
        this.passedChallengesCount = passedChallengesCount;
    }

    public double getOverallAccuracy() {
        return overallAccuracy;
    }

    public void setOverallAccuracy(double overallAccuracy) {
        this.overallAccuracy = overallAccuracy;
    }

    public SkillLevelLabel getSuggestedDifficulty() {
        return suggestedDifficulty;
    }

    public void setSuggestedDifficulty(SkillLevelLabel suggestedDifficulty) {
        this.suggestedDifficulty = suggestedDifficulty;
    }

    public SkillChallengeSummaryDto getDailyChallenge() {
        return dailyChallenge;
    }

    public void setDailyChallenge(SkillChallengeSummaryDto dailyChallenge) {
        this.dailyChallenge = dailyChallenge;
    }

    public List<StudentBadgeDto> getBadges() {
        return badges;
    }

    public void setBadges(List<StudentBadgeDto> badges) {
        this.badges = badges;
    }

    public List<TopicPerformanceDto> getTopicPerformances() {
        return topicPerformances;
    }

    public void setTopicPerformances(List<TopicPerformanceDto> topicPerformances) {
        this.topicPerformances = topicPerformances;
    }

    public List<String> getStrengths() {
        return strengths;
    }

    public void setStrengths(List<String> strengths) {
        this.strengths = strengths;
    }

    public List<String> getWeakTopics() {
        return weakTopics;
    }

    public void setWeakTopics(List<String> weakTopics) {
        this.weakTopics = weakTopics;
    }

    public List<ChallengeAttemptDto> getRecentAttempts() {
        return recentAttempts;
    }

    public void setRecentAttempts(List<ChallengeAttemptDto> recentAttempts) {
        this.recentAttempts = recentAttempts;
    }
}
