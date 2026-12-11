package com.dinesh.codearena.service;

import com.dinesh.codearena.dto.contest.ContestStatus;
import com.dinesh.codearena.dto.leaderboard.LeaderboardEntryDto;
import com.dinesh.codearena.dto.leaderboard.LeaderboardResponse;
import com.dinesh.codearena.dto.leaderboard.ProblemAttemptDto;
import com.dinesh.codearena.entity.Contest;
import com.dinesh.codearena.entity.ContestRegistration;
import com.dinesh.codearena.entity.Problem;
import com.dinesh.codearena.entity.Submission;
import com.dinesh.codearena.entity.Verdict;
import com.dinesh.codearena.repository.ContestRegistrationRepository;
import com.dinesh.codearena.repository.ProblemRepository;
import com.dinesh.codearena.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes ICPC-style contest standings with score, penalty minutes, and tie-breaking.
 */
@Service
@RequiredArgsConstructor
public class LeaderboardService {

    private final ContestService contestService;
    private final ProblemRepository problemRepository;
    private final ContestRegistrationRepository registrationRepository;
    private final SubmissionRepository submissionRepository;
    private final Clock clock = Clock.systemUTC();

    @Transactional(readOnly = true)
    public LeaderboardResponse getLeaderboard(Long contestId) {
        Contest contest = contestService.findContestOrThrow(contestId);
        List<Problem> problems = problemRepository.findByContestIdOrderByCodeAsc(contestId);
        List<ContestRegistration> registrations = registrationRepository.findByContestIdWithUser(contestId);
        List<Submission> submissions = submissionRepository.findByContestIdWithDetailsOrderBySubmittedAtAsc(contestId);

        Map<Long, ParticipantAccumulator> participants = new LinkedHashMap<>();
        for (ContestRegistration reg : registrations) {
            participants.put(
                    reg.getUser().getId(),
                    new ParticipantAccumulator(reg.getUser().getId(), reg.getUser().getUsername(), problems)
            );
        }

        for (Submission submission : submissions) {
            ParticipantAccumulator acc = participants.computeIfAbsent(
                    submission.getUser().getId(),
                    id -> new ParticipantAccumulator(id, submission.getUser().getUsername(), problems)
            );
            acc.recordSubmission(submission, contest.getStartTime(), contest.getPenaltyMinutes());
        }

        List<ParticipantAccumulator> sorted = participants.values().stream()
                .sorted(Comparator
                        .comparingInt(ParticipantAccumulator::getTotalScore).reversed()
                        .thenComparing(Comparator.comparingInt(ParticipantAccumulator::getSolvedCount).reversed())
                        .thenComparingLong(ParticipantAccumulator::getTotalPenaltyMinutes)
                        .thenComparing(
                                ParticipantAccumulator::getLastAcceptedAt,
                                Comparator.nullsLast(Comparator.naturalOrder())
                        )
                        .thenComparing(ParticipantAccumulator::getUsername))
                .toList();

        List<LeaderboardEntryDto> entries = assignRanks(sorted, problems);
        Instant now = Instant.now(clock);

        return new LeaderboardResponse(
                contest.getId(),
                contest.getTitle(),
                ContestStatus.fromWindow(contest.getStartTime(), contest.getEndTime(), now),
                contest.getPenaltyMinutes(),
                now,
                entries
        );
    }

    private List<LeaderboardEntryDto> assignRanks(
            List<ParticipantAccumulator> sorted,
            List<Problem> problems) {
        List<LeaderboardEntryDto> entries = new ArrayList<>(sorted.size());
        int currentRank = 0;
        ParticipantAccumulator previous = null;

        for (int i = 0; i < sorted.size(); i++) {
            ParticipantAccumulator current = sorted.get(i);
            if (previous == null || !current.isTiedWith(previous)) {
                currentRank = i + 1;
            }
            entries.add(current.toEntryDto(currentRank, problems));
            previous = current;
        }
        return entries;
    }

    private static final class ParticipantAccumulator {
        private final Long userId;
        private final String username;
        private final Map<Long, ProblemProgress> progressByProblemId = new HashMap<>();
        private int totalScore;
        private int solvedCount;
        private long totalPenaltyMinutes;
        private Instant lastAcceptedAt;

        ParticipantAccumulator(Long userId, String username, List<Problem> problems) {
            this.userId = userId;
            this.username = username;
            for (Problem problem : problems) {
                progressByProblemId.put(problem.getId(), new ProblemProgress(problem));
            }
        }

        void recordSubmission(Submission submission, Instant contestStart, int penaltyPerWrongAttempt) {
            ProblemProgress progress = progressByProblemId.get(submission.getProblem().getId());
            if (progress == null || progress.solved) {
                return;
            }

            if (submission.getVerdict() == Verdict.ACCEPTED) {
                progress.solved = true;
                progress.solvedAt = submission.getSubmittedAt();
                long solveMinutes = Math.max(0L, Duration.between(contestStart, submission.getSubmittedAt()).toMinutes());
                progress.penaltyMinutes = solveMinutes + (long) progress.attemptsBeforeAccept * penaltyPerWrongAttempt;

                this.solvedCount += 1;
                this.totalScore += progress.problem.getPoints();
                this.totalPenaltyMinutes += progress.penaltyMinutes;
                if (this.lastAcceptedAt == null || submission.getSubmittedAt().isAfter(this.lastAcceptedAt)) {
                    this.lastAcceptedAt = submission.getSubmittedAt();
                }
            } else {
                progress.attemptsBeforeAccept += 1;
            }
        }

        boolean isTiedWith(ParticipantAccumulator other) {
            return this.totalScore == other.totalScore
                    && this.solvedCount == other.solvedCount
                    && this.totalPenaltyMinutes == other.totalPenaltyMinutes;
        }

        LeaderboardEntryDto toEntryDto(int rank, List<Problem> orderedProblems) {
            List<ProblemAttemptDto> attemptDtos = orderedProblems.stream()
                    .map(p -> progressByProblemId.get(p.getId()).toDto())
                    .toList();
            return new LeaderboardEntryDto(
                    rank,
                    userId,
                    username,
                    totalScore,
                    solvedCount,
                    totalPenaltyMinutes,
                    lastAcceptedAt,
                    attemptDtos
            );
        }

        int getTotalScore() {
            return totalScore;
        }

        int getSolvedCount() {
            return solvedCount;
        }

        long getTotalPenaltyMinutes() {
            return totalPenaltyMinutes;
        }

        Instant getLastAcceptedAt() {
            return lastAcceptedAt;
        }

        String getUsername() {
            return username;
        }
    }

    private static final class ProblemProgress {
        private final Problem problem;
        private boolean solved;
        private int attemptsBeforeAccept;
        private long penaltyMinutes;
        private Instant solvedAt;

        ProblemProgress(Problem problem) {
            this.problem = problem;
        }

        ProblemAttemptDto toDto() {
            return new ProblemAttemptDto(
                    problem.getId(),
                    problem.getCode(),
                    problem.getPoints(),
                    solved,
                    attemptsBeforeAccept,
                    penaltyMinutes,
                    solvedAt
            );
        }
    }
}

