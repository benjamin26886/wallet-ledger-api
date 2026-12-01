package com.nick.wallet.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        Long userId,
        String fullName,
        String email,
        Long walletId
) {
}
