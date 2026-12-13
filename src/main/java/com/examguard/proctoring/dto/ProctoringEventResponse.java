package com.examguard.proctoring.dto;

import java.time.LocalDateTime;

public record ProctoringEventResponse(
    Long id,
    Long sessionId,
    String eventType,
    String eventDescription,
    String severity,
    LocalDateTime occurredAt,
    boolean reviewed,
    String reviewNotes
) {}