
package com.examguard.subject.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SubjectRequest(

    @NotNull(message = "Institution ID is required.")
    @Positive(message = "Institution ID must be a positive number.")
    Long institutionId,

    @NotBlank(message = "Subject name is required.")
    @Size(max = 150, message = "Subject name cannot exceed 150 characters.")
    String name,

    @NotBlank(message = "Subject code is required.")
    @Size(max = 50, message = "Subject code cannot exceed 50 characters.")
    @Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message = "Subject code can contain only letters, numbers, hyphens and underscores."
    )
    String code,

    @Size(max = 5000, message = "Description cannot exceed 5000 characters.")
    String description

) {
}
