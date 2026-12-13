package com.examguard.attempt.dto;

import java.math.BigDecimal;
import java.util.List;

import com.examguard.question.QuestionType;

public record AttemptQuestionResponse(
        Long id,
        Integer questionOrder,
        String questionText,
        QuestionType questionType,
        List<AttemptOptionResponse> options,
        BigDecimal marks,
        BigDecimal negativeMarks,
        String answerData,
        boolean markedForReview
) {
}