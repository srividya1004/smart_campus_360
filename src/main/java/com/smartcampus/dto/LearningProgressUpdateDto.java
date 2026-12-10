package com.smartcampus.dto;

import com.smartcampus.entity.LearningProgressStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LearningProgressUpdateDto {

    @NotNull(message = "Learning progress status is required")
    private LearningProgressStatus status;

    @Size(max = 500, message = "Notes must be at most 500 characters")
    private String studentNotes;

    public LearningProgressStatus getStatus() {
        return status;
    }

    public void setStatus(LearningProgressStatus status) {
        this.status = status;
    }

    public String getStudentNotes() {
        return studentNotes;
    }

    public void setStudentNotes(String studentNotes) {
        this.studentNotes = studentNotes;
    }
}
