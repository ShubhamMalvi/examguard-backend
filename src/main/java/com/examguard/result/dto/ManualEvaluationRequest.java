
package com.examguard.result.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ManualEvaluationRequest {

    @NotNull(message = "Student answer ID is required")
    @Positive(message = "Student answer ID must be positive")
    private Long studentAnswerId;

    @NotNull(message = "Marks awarded are required")
    @DecimalMin(
        value = "0.00",
        message = "Marks cannot be negative"
    )
    private BigDecimal marksAwarded;

    private String feedback;

    public Long getStudentAnswerId() {
        return studentAnswerId;
    }

    public void setStudentAnswerId(Long studentAnswerId) {
        this.studentAnswerId = studentAnswerId;
    }

    public BigDecimal getMarksAwarded() {
        return marksAwarded;
    }

    public void setMarksAwarded(BigDecimal marksAwarded) {
        this.marksAwarded = marksAwarded;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }
}
