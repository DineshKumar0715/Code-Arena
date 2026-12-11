package com.dinesh.codearena.dto.contest;

import java.time.Instant;

public record ContestRegistrationResponse(
        Long id,
        Long contestId,
        Long userId,
        String username,
        Instant registeredAt
) {
}

