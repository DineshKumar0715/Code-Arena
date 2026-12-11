package com.dinesh.codearena.dto.submission;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitCodeRequest(
        @NotNull(message = "Problem ID is required")
        Long problemId,

        @NotBlank(message = "Programming language is required")
        @Size(max = 30, message = "Language must not exceed 30 characters")
        String language,

        @NotBlank(message = "Source code is required")
        String sourceCode,

        @Size(max = 128, message = "Idempotency key must not exceed 128 characters")
        String idempotencyKey
) {
}

