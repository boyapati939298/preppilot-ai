package com.preppilot.ai.auth.dto;

import java.time.Instant;

import com.preppilot.ai.user.Role;
import com.preppilot.ai.user.User;

public record UserSummary(
        String id,
        String fullName,
        String email,
        Role role,
        Instant createdAt
) {
    public static UserSummary from(User user) {
        return new UserSummary(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
