package com.notifyhub.auth.service;

import com.notifyhub.auth.entity.RefreshToken;
import com.notifyhub.auth.entity.User;
import com.notifyhub.auth.repository.RefreshTokenRepository;
import com.notifyhub.common.exception.AuthenticationException;
import com.notifyhub.config.NotifyHubProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpiration;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               NotifyHubProperties properties) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpiration = properties.getJwt().getRefreshExpiration();
    }

    @Transactional
    public String createRefreshToken(User user) {
        String token = UUID.randomUUID().toString();
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(refreshExpiration);

        RefreshToken refreshToken = RefreshToken.builder()
                .userId(user.getId())
                .token(token)
                .expiresAt(expiresAt)
                .createdAt(now)
                .build();

        refreshTokenRepository.save(refreshToken);
        return token;
    }

    @Transactional(readOnly = true)
    public RefreshToken validateRefreshToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new AuthenticationException("Invalid refresh token"));

        if (refreshToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AuthenticationException("Refresh token has expired");
        }

        return refreshToken;
    }

    @Transactional
    public void revokeByUserId(UUID userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }
}
