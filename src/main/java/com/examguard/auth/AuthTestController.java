package com.examguard.auth;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthTestController {

    @GetMapping("/me")
    public Map<String, String> getCurrentUser(
            Authentication authentication
    ) {
        return Map.of(
                "username", authentication.getName(),
                "message", "JWT authentication successful"
        );
    }
}