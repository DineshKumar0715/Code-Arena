package com.dinesh.codearena.dto.leaderboard;

import com.dinesh.codearena.dto.contest.ContestStatus;

import java.time.Instant;
import java.util.List;

public record LeaderboardResponse(
        Long contestId,
        String contestTitle,
        ContestStatus status,
        Integer penaltyMinutes,
        Instant generatedAt,
        List<LeaderboardEntryDto> entries
) {
}

