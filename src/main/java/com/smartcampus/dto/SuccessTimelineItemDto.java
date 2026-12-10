package com.smartcampus.dto;

import java.time.LocalDate;

public class SuccessTimelineItemDto {

    private LocalDate date;
    private String category;
    private String title;
    private String detail;
    private String status;

    public SuccessTimelineItemDto() {
    }

    public SuccessTimelineItemDto(LocalDate date, String category, String title, String detail, String status) {
        this.date = date;
        this.category = category;
        this.title = title;
        this.detail = detail;
        this.status = status;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
