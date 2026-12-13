
package com.examguard.user.dto;

import java.util.Set;

import com.examguard.user.RoleName;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(

    @NotBlank(message = "First name is required.")
    @Size(max = 100, message = "First name cannot exceed 100 characters.")
    String firstName,

    @Size(max = 100, message = "Last name cannot exceed 100 characters.")
    String lastName,

    @NotBlank(message = "Username is required.")
    @Size(min = 3, max = 100, message = "Username must contain 3 to 100 characters.")
    @Pattern(
        regexp = "^[a-zA-Z0-9._-]+$",
        message = "Username can contain letters, numbers, dots, underscores and hyphens."
    )
    String username,

    @NotBlank(message = "Email is required.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 150, message = "Email cannot exceed 150 characters.")
    String email,

    @NotBlank(message = "Password is required.")
    @Size(min = 8, max = 72, message = "Password must contain 8 to 72 characters.")
    String password,

    @Size(max = 20, message = "Phone cannot exceed 20 characters.")
    String phone,

    @NotEmpty(message = "At least one role must be assigned.")
    Set<RoleName> roles

) {}
