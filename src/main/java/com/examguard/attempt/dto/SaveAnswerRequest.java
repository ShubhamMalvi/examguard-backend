
package com.examguard.attempt.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class SaveAnswerRequest {

    @NotNull(message = "Attempt question ID is required")
    @Positive(message = "Attempt question ID must be positive")
    private Long attemptQuestionId;

    private String answerData;

    private boolean markedForReview;

    public Long getAttemptQuestionId() {
        return attemptQuestionId;
    }

    public void setAttemptQuestionId(Long attemptQuestionId) {
        this.attemptQuestionId = attemptQuestionId;
    }

    public String getAnswerData() {
        return answerData;
    }

    public void setAnswerData(String answerData) {
        this.answerData = answerData;
    }

    public boolean isMarkedForReview() {
        return markedForReview;
    }

    public void setMarkedForReview(boolean markedForReview) {
        this.markedForReview = markedForReview;
    }
}
