
package com.examguard.assignment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record StudentAssignmentResponse(
        Long id,
        Instant assignedAt,
        AssignmentStatus assignmentStatus,
        Long examId,
        String examTitle,
        String examDescription,
        Integer durationMinutes,
        BigDecimal totalMarks,
        BigDecimal passMarks,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String examStatus,
        boolean webcamRequired
) {
}
