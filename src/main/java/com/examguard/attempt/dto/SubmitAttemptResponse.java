
package com.examguard.attempt.dto;

import java.time.LocalDateTime;

import com.examguard.attempt.AttemptStatus;

public record SubmitAttemptResponse(
        Long attemptId,
        AttemptStatus status,
        LocalDateTime submittedAt,
        String message
) {
}
