
package com.examguard.auth.dto;

import java.util.List;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Long userId,
        String username,
        String email,
        String firstName,
        String lastName,
        List<String> roles
) {
}
