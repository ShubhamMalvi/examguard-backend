
package com.examguard.user.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.examguard.user.RoleName;

public record UserResponse(

    Long id,
    String firstName,
    String lastName,
    String username,
    String email,
    String phone,
    boolean active,
    boolean emailVerified,
    Set<RoleName> roles,
    LocalDateTime lastLoginAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {}
