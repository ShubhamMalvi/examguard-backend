package com.examguard.auth;

import com.examguard.auth.dto.LoginResponse;

public record AuthLoginResult(
        LoginResponse loginResponse,
        String refreshToken
) {
}