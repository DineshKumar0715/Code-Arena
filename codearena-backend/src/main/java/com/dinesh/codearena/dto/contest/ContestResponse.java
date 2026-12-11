package com.dinesh.codearena.dto.contest;

import java.time.Instant;

public record ContestResponse(
        Long id,
        String title,
        String description,
        Instant startTime,
        Instant endTime,
        Integer penaltyMinutes,
        ContestStatus status,
        String createdByUsername,
        Instant createdAt,
        int problemCount,
        int registeredCount
) {
}

