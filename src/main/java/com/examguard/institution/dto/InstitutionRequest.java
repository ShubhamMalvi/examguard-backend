
package com.examguard.institution.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InstitutionRequest(

    @NotBlank(message = "Institution name is required.")
    @Size(max = 150, message = "Institution name cannot exceed 150 characters.")
    String name,

    @NotBlank(message = "Institution code is required.")
    @Size(max = 50, message = "Institution code cannot exceed 50 characters.")
    @Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message = "Institution code can contain only letters, numbers, hyphens and underscores."
    )
    String code,

    @Email(message = "Please provide a valid email address.")
    @Size(max = 150, message = "Email cannot exceed 150 characters.")
    String email,

    @Size(max = 20, message = "Phone number cannot exceed 20 characters.")
    String phone,

    String address

) {
}
