package com.examguard.proctoring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportProctoringEventRequest(
    @NotBlank(message = "Event type is required")
    @Size(max = 50)
    String eventType,

    @Size(max = 2000)
    String eventDescription
) {}