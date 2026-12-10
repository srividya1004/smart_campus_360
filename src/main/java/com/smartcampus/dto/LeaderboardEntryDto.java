package com.smartcampus.dto;

public class LeaderboardEntryDto {

    private int rank;
    private String displayName;
    private int totalXp;
    private int challengesPassed;
    private int badgeCount;

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public int getTotalXp() {
        return totalXp;
    }

    public void setTotalXp(int totalXp) {
        this.totalXp = totalXp;
    }

    public int getChallengesPassed() {
        return challengesPassed;
    }

    public void setChallengesPassed(int challengesPassed) {
        this.challengesPassed = challengesPassed;
    }

    public int getBadgeCount() {
        return badgeCount;
    }

    public void setBadgeCount(int badgeCount) {
        this.badgeCount = badgeCount;
    }
}
