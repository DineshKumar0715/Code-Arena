package com.dinesh.codearena.service;

import com.dinesh.codearena.entity.Problem;
import com.dinesh.codearena.entity.Verdict;

/**
 * Evaluates source code submissions for a contest problem.
 */
public interface JudgeService {

    EvaluationResult evaluate(String language, String sourceCode, Problem problem);

    record EvaluationResult(Verdict verdict, int executionTimeMs) {
    }
}

