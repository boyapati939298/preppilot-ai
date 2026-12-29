package com.preppilot.ai.auth.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserSummary user
) {
    public static AuthResponse bearer(String token, long expiresInMs, UserSummary user) {
        return new AuthResponse(token, "Bearer", expiresInMs, user);
    }
}
