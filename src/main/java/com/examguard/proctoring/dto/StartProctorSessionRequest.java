package com.examguard.proctoring.dto;

import jakarta.validation.constraints.NotNull;

public record StartProctorSessionRequest(
    @NotNull(message = "Webcam consent must be specified")
    Boolean webcamConsent
) {}