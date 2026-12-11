package com.dinesh.codearena.dto.problem;

import com.dinesh.codearena.entity.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateProblemRequest(
        @NotBlank(message = "Problem code is required")
        @Size(max = 20, message = "Problem code must not exceed 20 characters")
        String code,

        @NotBlank(message = "Problem title is required")
        @Size(max = 200, message = "Problem title must not exceed 200 characters")
        String title,

        @NotBlank(message = "Problem statement is required")
        String statement,

        @NotNull(message = "Difficulty is required")
        Difficulty difficulty,

        @NotNull(message = "Points are required")
        @Positive(message = "Points must be greater than zero")
        Integer points
) {
}

