package com.examguard.proctoring.dto;

import java.time.LocalDateTime;

public record ProctorSessionResponse(
    Long id,
    Long attemptId,
    Long proctorId,
    String status,
    boolean webcamConsent,
    LocalDateTime startedAt,
    LocalDateTime endedAt
) {}