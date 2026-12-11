package com.dinesh.codearena.service;

import com.dinesh.codearena.entity.Problem;
import com.dinesh.codearena.entity.Verdict;
import com.dinesh.codearena.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Deterministic in-process judge evaluator supporting common contest languages.
 * Designed behind {@link JudgeService} so an isolated container sandbox can be plugged in later.
 */
@Service
public class SimulatedJudgeService implements JudgeService {

    private static final Set<String> SUPPORTED_LANGUAGES = Set.of(
            "JAVA", "PYTHON", "CPP", "C", "JAVASCRIPT", "GO", "RUST"
    );

    @Override
    public EvaluationResult evaluate(String language, String sourceCode, Problem problem) {
        String normalizedLanguage = language.trim().toUpperCase();
        if (!SUPPORTED_LANGUAGES.contains(normalizedLanguage)) {
            throw new BadRequestException("Unsupported language: " + language
                    + ". Supported: " + String.join(", ", SUPPORTED_LANGUAGES));
        }

        String code = sourceCode.trim();
        String lower = code.toLowerCase();

        if (lower.contains("while(true)") || lower.contains("while (true)")
                || lower.contains("for(;;)") || lower.contains("tle")) {
            return new EvaluationResult(Verdict.TLE, 2000);
        }

        if (lower.contains("throw new") || lower.contains("runtimeexception")
                || lower.contains("zerodivisionerror") || lower.contains("runtime_error")) {
            return new EvaluationResult(Verdict.RUNTIME_ERROR, 35);
        }

        if (lower.contains("wrong_answer") || lower.contains("return -1")) {
            return new EvaluationResult(Verdict.WRONG_ANSWER, 24);
        }

        boolean looksComplete = code.length() >= 15 && (
                lower.contains("return")
                        || lower.contains("print")
                        || lower.contains("system.out")
                        || lower.contains("cout")
                        || lower.contains("console.log")
                        || lower.contains("accepted")
        );

        if (looksComplete) {
            int deterministicMs = 15 + Math.abs(code.hashCode() % 105);
            return new EvaluationResult(Verdict.ACCEPTED, deterministicMs);
        }

        return new EvaluationResult(Verdict.WRONG_ANSWER, 18);
    }
}

