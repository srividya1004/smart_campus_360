package com.smartcampus.dto;

import com.smartcampus.entity.LeaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LeaveReviewDto {

    @NotNull(message = "Review decision status is required")
    private LeaveStatus status;

    @Size(max = 500, message = "Admin remarks must be at most 500 characters")
    private String adminRemarks;

    public LeaveStatus getStatus() {
        return status;
    }

    public void setStatus(LeaveStatus status) {
        this.status = status;
    }

    public String getAdminRemarks() {
        return adminRemarks;
    }

    public void setAdminRemarks(String adminRemarks) {
        this.adminRemarks = adminRemarks;
    }
}
