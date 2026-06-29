package com.example.payment.user.dto.response;

import lombok.Builder;

import java.time.Instant;

/** Never exposes the password hash. */
@Builder
public record UserResponse(
        Long id,
        String email,
        String fullName,
        String role,
        boolean enabled,
        Instant createdAt
) {
}
