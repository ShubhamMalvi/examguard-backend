
package com.examguard.attempt.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.examguard.attempt.AttemptStatus;

public record StartAttemptResponse(
        Long attemptId,
        Long assignmentId,
        String examTitle,
        Integer attemptNumber,
        AttemptStatus status,
        LocalDateTime startedAt,
        LocalDateTime expiresAt,
        Long remainingSeconds,
        boolean webcamRequired,
        List<AttemptQuestionResponse> questions
) {
}
