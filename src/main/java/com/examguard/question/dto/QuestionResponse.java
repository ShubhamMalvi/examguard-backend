
package com.examguard.question.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.examguard.question.Difficulty;
import com.examguard.question.QuestionType;

public record QuestionResponse(
    Long id,
    Long subjectId,
    String subjectName,
    Long createdById,
    String questionText,
    QuestionType questionType,
    Difficulty difficulty,
    BigDecimal positiveMarks,
    BigDecimal negativeMarks,
    String explanation,
    String correctAnswer,
    boolean active,
    List<QuestionOptionResponse> options,
    Instant createdAt,
    Instant updatedAt
) {
}
