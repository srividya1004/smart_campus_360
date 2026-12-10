package com.smartcampus.dto;

import com.smartcampus.entity.NotificationTargetRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class NotificationDto {

    private Long id;

    @NotBlank(message = "Title is required")
    @Size(max = 180, message = "Title must be at most 180 characters")
    private String title;

    @NotBlank(message = "Message is required")
    @Size(max = 2000, message = "Message must be at most 2000 characters")
    private String message;

    @NotNull(message = "Target role is required")
    private NotificationTargetRole targetRole;

    @Size(max = 100, message = "Department must be at most 100 characters")
    private String department;

    private LocalDate createdDate;

    @NotNull(message = "Expiry date is required")
    private LocalDate expiryDate;

    private String createdBy;
    private boolean expired;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public NotificationTargetRole getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(NotificationTargetRole targetRole) {
        this.targetRole = targetRole;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public LocalDate getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDate createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public boolean isExpired() {
        return expired;
    }

    public void setExpired(boolean expired) {
        this.expired = expired;
    }
}
