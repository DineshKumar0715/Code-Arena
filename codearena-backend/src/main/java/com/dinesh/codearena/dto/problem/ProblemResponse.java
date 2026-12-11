package com.dinesh.codearena.dto.problem;

import com.dinesh.codearena.entity.Difficulty;

public record ProblemResponse(
        Long id,
        Long contestId,
        String code,
        String title,
        String statement,
        Difficulty difficulty,
        Integer points
) {
}

