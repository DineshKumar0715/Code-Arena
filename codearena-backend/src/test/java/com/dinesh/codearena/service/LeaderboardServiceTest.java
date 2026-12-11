package com.dinesh.codearena.service;

import com.dinesh.codearena.dto.leaderboard.LeaderboardResponse;
import com.dinesh.codearena.entity.Contest;
import com.dinesh.codearena.entity.ContestRegistration;
import com.dinesh.codearena.entity.Difficulty;
import com.dinesh.codearena.entity.Problem;
import com.dinesh.codearena.entity.Role;
import com.dinesh.codearena.entity.Submission;
import com.dinesh.codearena.entity.User;
import com.dinesh.codearena.entity.Verdict;
import com.dinesh.codearena.repository.ContestRegistrationRepository;
import com.dinesh.codearena.repository.ProblemRepository;
import com.dinesh.codearena.repository.SubmissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceTest {

    @Mock
    private ContestService contestService;
    @Mock
    private ProblemRepository problemRepository;
    @Mock
    private ContestRegistrationRepository registrationRepository;
    @Mock
    private SubmissionRepository submissionRepository;

    @InjectMocks
    private LeaderboardService leaderboardService;

    @Test
    void getLeaderboard_computesIcpcPenaltyAndTieBreakingCorrectly() {
        Instant start = Instant.now().minusSeconds(3600);
        Instant end = start.plusSeconds(7200);

        User alice = User.builder().id(1L).username("alice").role(Role.PARTICIPANT).build();
        User bob = User.builder().id(2L).username("bob").role(Role.PARTICIPANT).build();

        Contest contest = Contest.builder()
                .id(10L)
                .title("Spring Cup")
                .startTime(start)
                .endTime(end)
                .penaltyMinutes(20)
                .createdBy(alice)
                .build();

        Problem pA = Problem.builder().id(100L).contest(contest).code("A").title("Alpha").statement("...").difficulty(Difficulty.EASY).points(100).build();
        Problem pB = Problem.builder().id(101L).contest(contest).code("B").title("Beta").statement("...").difficulty(Difficulty.MEDIUM).points(200).build();

        List<ContestRegistration> regs = List.of(
                ContestRegistration.builder().id(1L).contest(contest).user(alice).registeredAt(start).build(),
                ContestRegistration.builder().id(2L).contest(contest).user(bob).registeredAt(start).build()
        );

        // Alice: 1 WA on A then AC at +10m => 10 + 20 = 30m; 2 WAs on unsolved B (no penalty added); 1 extra AC on A ignored.
        // Bob: AC on A at +15m with 0 WA => 15m (beats Alice on lower penalty).
        List<Submission> submissions = List.of(
                submission(1L, contest, pA, alice, Verdict.WRONG_ANSWER, start.plusSeconds(300)),
                submission(2L, contest, pA, alice, Verdict.ACCEPTED, start.plusSeconds(600)),
                submission(3L, contest, pA, alice, Verdict.ACCEPTED, start.plusSeconds(900)),
                submission(4L, contest, pB, alice, Verdict.TLE, start.plusSeconds(1000)),
                submission(5L, contest, pB, alice, Verdict.WRONG_ANSWER, start.plusSeconds(1100)),
                submission(6L, contest, pA, bob, Verdict.ACCEPTED, start.plusSeconds(900))
        );

        when(contestService.findContestOrThrow(10L)).thenReturn(contest);
        when(problemRepository.findByContestIdOrderByCodeAsc(10L)).thenReturn(List.of(pA, pB));
        when(registrationRepository.findByContestIdWithUser(10L)).thenReturn(regs);
        when(submissionRepository.findByContestIdWithDetailsOrderBySubmittedAtAsc(10L)).thenReturn(submissions);

        LeaderboardResponse response = leaderboardService.getLeaderboard(10L);

        assertThat(response.entries()).hasSize(2);
        assertThat(response.entries().get(0).username()).isEqualTo("bob");
        assertThat(response.entries().get(0).rank()).isEqualTo(1);
        assertThat(response.entries().get(0).totalScore()).isEqualTo(100);
        assertThat(response.entries().get(0).totalPenaltyMinutes()).isEqualTo(15);

        assertThat(response.entries().get(1).username()).isEqualTo("alice");
        assertThat(response.entries().get(1).rank()).isEqualTo(2);
        assertThat(response.entries().get(1).totalScore()).isEqualTo(100);
        assertThat(response.entries().get(1).totalPenaltyMinutes()).isEqualTo(30);
        assertThat(response.entries().get(1).problems().get(1).solved()).isFalse();
        assertThat(response.entries().get(1).problems().get(1).attemptsBeforeAccept()).isEqualTo(2);
    }

    private Submission submission(Long id, Contest contest, Problem problem, User user, Verdict verdict, Instant at) {
        return Submission.builder()
                .id(id)
                .idempotencyKey("key-" + id)
                .contest(contest)
                .problem(problem)
                .user(user)
                .language("JAVA")
                .sourceCode("code")
                .verdict(verdict)
                .executionTimeMs(20)
                .submittedAt(at)
                .build();
    }
}

