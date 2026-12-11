package com.dinesh.codearena.dto.leaderboard;

import java.time.Instant;

public record ProblemAttemptDto(
        Long problemId,
        String problemCode,
        Integer points,
        boolean solved,
        int attemptsBeforeAccept,
        long penaltyMinutes,
        Instant solvedAt
) {
}

