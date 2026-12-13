package com.examguard.proctoring.dto;

import java.time.Instant;

public record ProctorAssignmentResponse(
    Long id,
    Long examId,
    String examTitle,
    Long proctorId,
    String proctorName,
    String proctorUsername,
    Instant assignedAt
) {}