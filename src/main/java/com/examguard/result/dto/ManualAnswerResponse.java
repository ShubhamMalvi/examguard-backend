
package com.examguard.result.dto;

import java.math.BigDecimal;

public record ManualAnswerResponse(
        Long studentAnswerId,
        Long attemptQuestionId,
        Integer questionOrder,
        String questionText,
        String questionType,
        BigDecimal maximumMarks,
        String answerData,
        boolean markedForReview,
        BigDecimal marksAwarded,
        String feedback,
        String reviewerName,
        boolean reviewed
) {
}
