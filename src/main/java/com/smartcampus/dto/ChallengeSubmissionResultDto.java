package com.smartcampus.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class ChallengeSubmissionResultDto {

    private Long attemptId;
    private Long challengeId;
    private String challengeTitle;
    private LocalDate submittedDate;
    private Instant submittedAt;
    private int scoreEarned;
    private int maxScore;
    private int correctCount;
    private int totalQuestions;
    private double accuracyPercentage;
    private int xpAwarded;
    private int totalXpEarnedForChallenge;
    private int maxChallengeXp;
    private boolean passed;
    private String xpNote;
    private String reassessmentSuggestion;
    private List<StudentBadgeDto> newlyUnlockedBadges;
    private List<ChallengeQuestionFeedbackDto> feedback;

    public Long getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(Long attemptId) {
        this.attemptId = attemptId;
    }

    public Long getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(Long challengeId) {
        this.challengeId = challengeId;
    }

    public String getChallengeTitle() {
        return challengeTitle;
    }

    public void setChallengeTitle(String challengeTitle) {
        this.challengeTitle = challengeTitle;
    }

    public LocalDate getSubmittedDate() {
        return submittedDate;
    }

    public void setSubmittedDate(LocalDate submittedDate) {
        this.submittedDate = submittedDate;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public int getScoreEarned() {
        return scoreEarned;
    }

    public void setScoreEarned(int scoreEarned) {
        this.scoreEarned = scoreEarned;
    }

    public int getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(int maxScore) {
        this.maxScore = maxScore;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(int correctCount) {
        this.correctCount = correctCount;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public double getAccuracyPercentage() {
        return accuracyPercentage;
    }

    public void setAccuracyPercentage(double accuracyPercentage) {
        this.accuracyPercentage = accuracyPercentage;
    }

    public int getXpAwarded() {
        return xpAwarded;
    }

    public void setXpAwarded(int xpAwarded) {
        this.xpAwarded = xpAwarded;
    }

    public int getTotalXpEarnedForChallenge() {
        return totalXpEarnedForChallenge;
    }

    public void setTotalXpEarnedForChallenge(int totalXpEarnedForChallenge) {
        this.totalXpEarnedForChallenge = totalXpEarnedForChallenge;
    }

    public int getMaxChallengeXp() {
        return maxChallengeXp;
    }

    public void setMaxChallengeXp(int maxChallengeXp) {
        this.maxChallengeXp = maxChallengeXp;
    }

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    public String getXpNote() {
        return xpNote;
    }

    public void setXpNote(String xpNote) {
        this.xpNote = xpNote;
    }

    public String getReassessmentSuggestion() {
        return reassessmentSuggestion;
    }

    public void setReassessmentSuggestion(String reassessmentSuggestion) {
        this.reassessmentSuggestion = reassessmentSuggestion;
    }

    public List<StudentBadgeDto> getNewlyUnlockedBadges() {
        return newlyUnlockedBadges;
    }

    public void setNewlyUnlockedBadges(List<StudentBadgeDto> newlyUnlockedBadges) {
        this.newlyUnlockedBadges = newlyUnlockedBadges;
    }

    public List<ChallengeQuestionFeedbackDto> getFeedback() {
        return feedback;
    }

    public void setFeedback(List<ChallengeQuestionFeedbackDto> feedback) {
        this.feedback = feedback;
    }
}
