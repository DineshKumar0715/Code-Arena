package com.dinesh.codearena.dto.auth;

import com.dinesh.codearena.entity.Role;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String username,
        String email,
        Role role,
        Instant createdAt
) {
}

