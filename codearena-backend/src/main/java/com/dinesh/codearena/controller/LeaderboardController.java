package com.dinesh.codearena.controller;

import com.dinesh.codearena.dto.leaderboard.LeaderboardResponse;
import com.dinesh.codearena.service.LeaderboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contests/{contestId}/leaderboard")
@RequiredArgsConstructor
@Tag(name = "Leaderboard", description = "Real-time ICPC-style contest rankings and penalty breakdown")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @GetMapping
    @Operation(summary = "Compute and return the live contest leaderboard")
    public ResponseEntity<LeaderboardResponse> getLeaderboard(@PathVariable Long contestId) {
        return ResponseEntity.ok(leaderboardService.getLeaderboard(contestId));
    }
}

