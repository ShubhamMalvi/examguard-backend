
package com.examguard.auth;

import java.time.Duration;

import com.examguard.auth.dto.LoginRequest;
import com.examguard.auth.dto.LoginResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "refreshToken";

    private static final long REFRESH_TOKEN_VALIDITY_DAYS = 7;

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final boolean secureCookies;
    private final String sameSite;

    public AuthController(
            AuthService authService,
            RefreshTokenService refreshTokenService,
            @Value("${app.cookie.secure:false}") boolean secureCookies,
            @Value("${app.cookie.same-site:Strict}") String sameSite
    ) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
        this.secureCookies = secureCookies;
        this.sameSite = sameSite;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthLoginResult result = authService.login(request);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        createRefreshCookie(result.refreshToken()).toString()
                )
                .body(result.loginResponse());
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(
                    name = REFRESH_COOKIE_NAME,
                    required = false
            ) String refreshToken
    ) {
        AuthLoginResult result = authService.refresh(refreshToken);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        createRefreshCookie(result.refreshToken()).toString()
                )
                .body(result.loginResponse());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(
                    name = REFRESH_COOKIE_NAME,
                    required = false
            ) String refreshToken
    ) {
        refreshTokenService.revokeRefreshToken(refreshToken);

        ResponseCookie clearCookie = ResponseCookie
                .from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite(sameSite)
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();

        return ResponseEntity.noContent()
                .header(
                        HttpHeaders.SET_COOKIE,
                        clearCookie.toString()
                )
                .build();
    }

    private ResponseCookie createRefreshCookie(String token) {

        return ResponseCookie
                .from(REFRESH_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite(sameSite)
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(REFRESH_TOKEN_VALIDITY_DAYS))
                .build();
    }
}
