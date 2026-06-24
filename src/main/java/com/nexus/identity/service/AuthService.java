package com.nexus.identity.service;

import com.nexus.identity.dto.request.LoginRequest;
import com.nexus.identity.dto.request.RefreshTokenRequest;
import com.nexus.identity.dto.request.RegisterRequest;
import com.nexus.identity.dto.response.ApiResponse;
import com.nexus.identity.dto.response.AuthResponse;
import com.nexus.identity.entity.RefreshToken;
import com.nexus.identity.entity.Role;
import com.nexus.identity.entity.User;
import com.nexus.identity.event.UserLoggedInEvent;
import com.nexus.identity.event.UserRegisteredEvent;
import com.nexus.identity.exception.BadRequestException;
import com.nexus.identity.exception.ResourceNotFoundException;
import com.nexus.identity.producer.UserEventProducer;
import com.nexus.identity.repository.RefreshTokenRepository;
import com.nexus.identity.repository.UserRepository;
import com.nexus.identity.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserEventProducer userEventProducer;

    public ApiResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException(
                    "Email already registered"
            );
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(
                        passwordEncoder.encode(
                                request.getPassword()
                        )
                )
                .role(Role.USER)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        User savedUser = userRepository.save(user);

        userEventProducer.publishUserRegisteredEvent(
                new UserRegisteredEvent(
                        UUID.randomUUID().toString(),
                        savedUser.getId().toString(),
                        savedUser.getEmail(),
                        Instant.now()
                )
        );

        return ApiResponse.builder()
                .message("User registered successfully")
                .timestamp(LocalDateTime.now())
                .build();
    }

    public AuthResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new BadRequestException("Invalid credentials"));

        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .builder()
                        .username(user.getEmail())
                        .password(user.getPassword())
                        .authorities(
                                "ROLE_" + user.getRole().name()
                        )
                        .build();

        String accessToken =
                jwtService.generateAccessToken(user);

        String refreshTokenValue =
                jwtService.generateRefreshToken(userDetails);

        RefreshToken refreshToken = RefreshToken.builder()
                .token(refreshTokenValue)
                .user(user)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .revoked(false)
                .createdAt(LocalDateTime.now())
                .build();

        refreshTokenRepository.save(refreshToken);

        userEventProducer.publishUserLoggedInEvent(
                new UserLoggedInEvent(
                        UUID.randomUUID().toString(),
                        user.getId().toString(),
                        user.getEmail(),
                        Instant.now()
                )
        );

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .tokenType("Bearer")
                .expiresIn(900L)
                .build();
    }
    @Transactional
    public AuthResponse refreshToken(
            RefreshTokenRequest request
    ) {

        RefreshToken refreshToken =
                refreshTokenRepository
                        .findByToken(request.getRefreshToken())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Refresh token not found"
                                ));

        if (Boolean.TRUE.equals(refreshToken.getRevoked())) {
            throw new BadRequestException(
                    "Refresh token revoked"
            );
        }

        if (refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException(
                    "Refresh token expired"
            );
        }

        User user = refreshToken.getUser();

        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .builder()
                        .username(user.getEmail())
                        .password(user.getPassword())
                        .authorities(
                                "ROLE_" + user.getRole().name()
                        )
                        .build();

        String accessToken =
                jwtService.generateAccessToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(900L)
                .build();
    }

    public ApiResponse logout(
            RefreshTokenRequest request
    ) {

        RefreshToken refreshToken =
                refreshTokenRepository
                        .findByToken(request.getRefreshToken())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Refresh token not found"
                                ));

        refreshToken.setRevoked(true);

        refreshTokenRepository.save(refreshToken);

        return ApiResponse.builder()
                .message("Logged out successfully")
                .timestamp(LocalDateTime.now())
                .build();
    }
}