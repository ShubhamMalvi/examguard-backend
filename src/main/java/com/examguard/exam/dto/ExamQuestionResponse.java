
package com.examguard.exam.dto;

import java.math.BigDecimal;

public record ExamQuestionResponse(

    Long id,

    Long questionId,

    String questionText,

    String questionType,

    String difficulty,

    Integer questionOrder,

    BigDecimal marks

) {
}
