package com.dinesh.codearena.service;

import com.dinesh.codearena.dto.submission.SubmissionResponse;
import com.dinesh.codearena.dto.submission.SubmitCodeRequest;
import com.dinesh.codearena.entity.Contest;
import com.dinesh.codearena.entity.Problem;
import com.dinesh.codearena.entity.Submission;
import com.dinesh.codearena.entity.User;
import com.dinesh.codearena.exception.BadRequestException;
import com.dinesh.codearena.exception.ContestWindowException;
import com.dinesh.codearena.exception.DuplicateResourceException;
import com.dinesh.codearena.exception.ResourceNotFoundException;
import com.dinesh.codearena.repository.ContestRegistrationRepository;
import com.dinesh.codearena.repository.ProblemRepository;
import com.dinesh.codearena.repository.SubmissionRepository;
import com.dinesh.codearena.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Handles idempotent code submissions, contest window checks, and judge evaluation.
 */
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final ContestService contestService;
    private final ProblemRepository problemRepository;
    private final ContestRegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final JudgeService judgeService;
    private final Clock clock = Clock.systemUTC();

    @Transactional
    public SubmissionResponse submit(
            Long contestId,
            Long userId,
            SubmitCodeRequest request,
            String headerIdempotencyKey) {

        String idempotencyKey = resolveIdempotencyKey(request.idempotencyKey(), headerIdempotencyKey);

        Optional<Submission> existingOpt = submissionRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            Submission existing = existingOpt.get();
            boolean sameTarget = existing.getUser().getId().equals(userId)
                    && existing.getContest().getId().equals(contestId)
                    && existing.getProblem().getId().equals(request.problemId());
            if (!sameTarget) {
                throw new DuplicateResourceException("Idempotency key is already bound to another submission");
            }
            return toSubmissionResponse(existing);
        }

        Contest contest = contestService.findContestOrThrow(contestId);
        Instant now = Instant.now(clock);
        if (now.isBefore(contest.getStartTime()) || !now.isBefore(contest.getEndTime())) {
            throw new ContestWindowException("Submissions are only accepted while the contest is live");
        }

        if (!registrationRepository.existsByContestIdAndUserId(contestId, userId)) {
            throw new BadRequestException("User must register for the contest before submitting");
        }

        Problem problem = problemRepository.findById(request.problemId())
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + request.problemId()));
        if (!problem.getContest().getId().equals(contestId)) {
            throw new BadRequestException("Problem " + request.problemId() + " does not belong to contest " + contestId);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        JudgeService.EvaluationResult evaluation = judgeService.evaluate(
                request.language(),
                request.sourceCode(),
                problem
        );

        Submission submission = Submission.builder()
                .idempotencyKey(idempotencyKey)
                .contest(contest)
                .problem(problem)
                .user(user)
                .language(request.language().trim().toUpperCase())
                .sourceCode(request.sourceCode())
                .verdict(evaluation.verdict())
                .executionTimeMs(evaluation.executionTimeMs())
                .submittedAt(now)
                .build();

        Submission saved = submissionRepository.save(submission);
        return toSubmissionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> listSubmissions(Long contestId, Long requesterId, boolean isAdmin) {
        contestService.findContestOrThrow(contestId);
        List<Submission> submissions = isAdmin
                ? submissionRepository.findByContestIdWithDetailsOrderBySubmittedAtAsc(contestId)
                : submissionRepository.findByContestIdAndUserIdWithDetailsOrderBySubmittedAtDesc(contestId, requesterId);
        return submissions.stream().map(this::toSubmissionResponse).toList();
    }

    @Transactional(readOnly = true)
    public SubmissionResponse getSubmission(Long submissionId, Long requesterId, boolean isAdmin) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found with id: " + submissionId));
        if (!isAdmin && !submission.getUser().getId().equals(requesterId)) {
            throw new AccessDeniedException("You are not authorized to view this submission");
        }
        return toSubmissionResponse(submission);
    }

    private String resolveIdempotencyKey(String bodyKey, String headerKey) {
        String resolved = (headerKey != null && !headerKey.isBlank()) ? headerKey.trim() : bodyKey;
        if (resolved == null || resolved.isBlank()) {
            throw new BadRequestException("An idempotency key (header 'Idempotency-Key' or body 'idempotencyKey') is required");
        }
        if (resolved.length() > 128) {
            throw new BadRequestException("Idempotency key must not exceed 128 characters");
        }
        return resolved.trim();
    }

    private SubmissionResponse toSubmissionResponse(Submission submission) {
        return new SubmissionResponse(
                submission.getId(),
                submission.getIdempotencyKey(),
                submission.getContest().getId(),
                submission.getProblem().getId(),
                submission.getProblem().getCode(),
                submission.getUser().getId(),
                submission.getUser().getUsername(),
                submission.getLanguage(),
                submission.getSourceCode(),
                submission.getVerdict(),
                submission.getExecutionTimeMs(),
                submission.getSubmittedAt()
        );
    }
}

