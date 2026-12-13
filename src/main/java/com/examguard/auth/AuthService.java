
package com.examguard.auth;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.examguard.auth.dto.LoginRequest;
import com.examguard.auth.dto.LoginResponse;
import com.examguard.security.JwtService;
import com.examguard.user.User;
import com.examguard.user.UserRepository;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public AuthLoginResult login(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.getUsername(),
                                request.getPassword()
                        )
                );

        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        User user = userRepository.findByUsername(
                userDetails.getUsername()
        ).orElseThrow();

        user.setLastLoginAt(LocalDateTime.now());

        String accessToken =
                jwtService.generateAccessToken(userDetails);

        RefreshTokenResult refreshTokenResult =
                refreshTokenService.createRefreshToken(user);

        LoginResponse loginResponse = buildLoginResponse(
                user,
                accessToken
        );

        return new AuthLoginResult(
                loginResponse,
                refreshTokenResult.token()
        );
    }

    @Transactional
    public AuthLoginResult refresh(String rawRefreshToken) {

        RefreshTokenResult refreshTokenResult =
                refreshTokenService.rotateRefreshToken(
                        rawRefreshToken
                );

        User user = userRepository.findByUsername(
                refreshTokenResult.username()
        ).orElseThrow();

        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername(user.getUsername())
                        .password(user.getPasswordHash())
                        .disabled(!user.isActive())
                        .authorities(
                                user.getRoles()
                                        .stream()
                                        .map(role ->
                                                new SimpleGrantedAuthority(
                                                        "ROLE_" + role.getName().name()
                                                )
                                        )
                                        .toList()
                        )
                        .build();

        String accessToken =
                jwtService.generateAccessToken(userDetails);

        LoginResponse loginResponse = buildLoginResponse(
                user,
                accessToken
        );

        return new AuthLoginResult(
                loginResponse,
                refreshTokenResult.token()
        );
    }

    private LoginResponse buildLoginResponse(
            User user,
            String accessToken
    ) {

        List<String> roles = user.getRoles()
                .stream()
                .map(role -> role.getName().name())
                .sorted()
                .toList();

        return new LoginResponse(
                accessToken,
                "Bearer",
                900,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                roles
        );
    }
}
