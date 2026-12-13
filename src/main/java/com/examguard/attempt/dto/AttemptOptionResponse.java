package com.examguard.attempt.dto;

public record AttemptOptionResponse(
        Long id,
        String optionText,
        Integer optionOrder
) {
}