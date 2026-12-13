package com.examguard.proctoring.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignProctorRequest(
    @NotEmpty(message = "Select at least one proctor")
    List<@NotNull @Positive Long> proctorIds
) {}