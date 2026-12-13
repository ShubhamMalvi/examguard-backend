
package com.examguard.auth;

import java.time.LocalDateTime;

public record RefreshTokenResult(
        String token,
        LocalDateTime expiresAt,
        String username
) {
}
