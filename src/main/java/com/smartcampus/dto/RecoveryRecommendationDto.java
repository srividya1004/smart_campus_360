package com.smartcampus.dto;

public class RecoveryRecommendationDto {

    private String area;
    private String priority;
    private String reason;
    private String actionPlan;

    public RecoveryRecommendationDto() {
    }

    public RecoveryRecommendationDto(String area, String priority, String reason, String actionPlan) {
        this.area = area;
        this.priority = priority;
        this.reason = reason;
        this.actionPlan = actionPlan;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getActionPlan() {
        return actionPlan;
    }

    public void setActionPlan(String actionPlan) {
        this.actionPlan = actionPlan;
    }
}
