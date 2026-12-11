package com.dinesh.codearena.service;

import com.dinesh.codearena.dto.problem.CreateProblemRequest;
import com.dinesh.codearena.dto.problem.ProblemResponse;
import com.dinesh.codearena.entity.Contest;
import com.dinesh.codearena.entity.Problem;
import com.dinesh.codearena.exception.DuplicateResourceException;
import com.dinesh.codearena.exception.ResourceNotFoundException;
import com.dinesh.codearena.repository.ProblemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages coding problems within contests.
 */
@Service
@RequiredArgsConstructor
public class ProblemService {

    private final ProblemRepository problemRepository;
    private final ContestService contestService;

    @Transactional
    public ProblemResponse addProblem(Long contestId, CreateProblemRequest request) {
        Contest contest = contestService.findContestOrThrow(contestId);
        String normalizedCode = request.code().trim().toUpperCase();

        if (problemRepository.existsByContestIdAndCode(contestId, normalizedCode)) {
            throw new DuplicateResourceException(
                    "Problem with code '" + normalizedCode + "' already exists in contest " + contestId
            );
        }

        Problem problem = Problem.builder()
                .contest(contest)
                .code(normalizedCode)
                .title(request.title().trim())
                .statement(request.statement())
                .difficulty(request.difficulty())
                .points(request.points())
                .build();

        Problem saved = problemRepository.save(problem);
        return toProblemResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ProblemResponse> listProblems(Long contestId) {
        contestService.findContestOrThrow(contestId);
        return problemRepository.findByContestIdOrderByCodeAsc(contestId)
                .stream()
                .map(this::toProblemResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProblemResponse getProblem(Long contestId, Long problemId) {
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + problemId));
        if (!problem.getContest().getId().equals(contestId)) {
            throw new ResourceNotFoundException(
                    "Problem " + problemId + " does not belong to contest " + contestId
            );
        }
        return toProblemResponse(problem);
    }

    private ProblemResponse toProblemResponse(Problem problem) {
        return new ProblemResponse(
                problem.getId(),
                problem.getContest().getId(),
                problem.getCode(),
                problem.getTitle(),
                problem.getStatement(),
                problem.getDifficulty(),
                problem.getPoints()
        );
    }
}

