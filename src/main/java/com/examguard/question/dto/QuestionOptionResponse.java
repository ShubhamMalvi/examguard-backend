
package com.examguard.question.dto;

public record QuestionOptionResponse(
    Long id,
    String optionText,
    Integer optionOrder,
    boolean correct
) {
}
