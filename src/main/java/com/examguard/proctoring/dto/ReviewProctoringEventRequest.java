package com.examguard.proctoring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewProctoringEventRequest(
    @NotBlank(message = "Review notes are required")
    @Size(max = 2000)
    String reviewNotes
) {}