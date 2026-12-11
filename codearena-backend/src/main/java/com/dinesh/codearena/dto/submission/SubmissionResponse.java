package com.dinesh.codearena.dto.submission;

import com.dinesh.codearena.entity.Verdict;

import java.time.Instant;

public record SubmissionResponse(
        Long id,
        String idempotencyKey,
        Long contestId,
        Long problemId,
        String problemCode,
        Long userId,
        String username,
        String language,
        String sourceCode,
        Verdict verdict,
        Integer executionTimeMs,
        Instant submittedAt
) {
}

