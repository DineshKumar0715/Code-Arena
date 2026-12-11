package com.dinesh.codearena.dto.leaderboard;

import java.time.Instant;
import java.util.List;

public record LeaderboardEntryDto(
        int rank,
        Long userId,
        String username,
        int totalScore,
        int solvedCount,
        long totalPenaltyMinutes,
        Instant lastAcceptedAt,
        List<ProblemAttemptDto> problems
) {
}

