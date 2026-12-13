
package com.examguard.result.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.examguard.result.ResultStatus;

public record ExamResultResponse(
        Long id,
        Long attemptId,
        Long assignmentId,
        String examTitle,
        String studentName,
        String studentUsername,
        BigDecimal totalMarks,
        BigDecimal marksObtained,
        BigDecimal percentage,
        String grade,
        ResultStatus resultStatus,
        LocalDateTime evaluatedAt,
        LocalDateTime publishedAt
) {
}
