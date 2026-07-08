package com.notifyhub.auth.service;

import com.notifyhub.auth.dto.AuthResponse;
import com.notifyhub.auth.dto.RegisterResponse;
import com.notifyhub.auth.entity.User;
import com.notifyhub.auth.repository.UserRepository;
import com.notifyhub.common.exception.AuthenticationException;
import com.notifyhub.config.NotifyHubProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final long accessExpiration;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       RefreshTokenService refreshTokenService,
                       NotifyHubProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.accessExpiration = properties.getJwt().getAccessExpiration();
    }

    @Transactional
    public RegisterResponse register(String email, String password) {
        String hashedPassword = passwordEncoder.encode(password);

        User user = User.builder()
                .email(email)
                .password(hashedPassword)
                .role("ADMIN")
                .createdAt(Instant.now())
                .build();

        User savedUser = userRepository.save(user);

        return RegisterResponse.builder()
                .id(savedUser.getId())
                .email(savedUser.getEmail())
                .build();
    }

    @Transactional
    public AuthResponse login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AuthenticationException("Invalid email or password"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new AuthenticationException("Invalid email or password");
        }

        String accessToken = jwtTokenProvider.generateToken(user);
        String refreshToken = refreshTokenService.createRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(accessExpiration)
                .build();
    }

    @Transactional
    public AuthResponse refresh(String refreshTokenValue) {
        var refreshToken = refreshTokenService.validateRefreshToken(refreshTokenValue);

        User user = userRepository.findById(refreshToken.getUserId())
                .orElseThrow(() -> new AuthenticationException("User not found"));

        // Revoke old tokens and issue new ones
        refreshTokenService.revokeByUserId(user.getId());

        String accessToken = jwtTokenProvider.generateToken(user);
        String newRefreshToken = refreshTokenService.createRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(accessExpiration)
                .build();
    }
}
