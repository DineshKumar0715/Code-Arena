package com.dinesh.codearena.controller;

import com.dinesh.codearena.dto.contest.ContestRegistrationResponse;
import com.dinesh.codearena.dto.contest.ContestResponse;
import com.dinesh.codearena.dto.contest.CreateContestRequest;
import com.dinesh.codearena.security.CustomUserDetails;
import com.dinesh.codearena.service.ContestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/contests")
@RequiredArgsConstructor
@Tag(name = "Contests", description = "Contest lifecycle and participant registration")
public class ContestController {

    private final ContestService contestService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new coding contest (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ContestResponse> createContest(
            @Valid @RequestBody CreateContestRequest request,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contestService.createContest(request, principal.getId()));
    }

    @GetMapping
    @Operation(summary = "List all contests")
    public ResponseEntity<List<ContestResponse>> listContests() {
        return ResponseEntity.ok(contestService.listContests());
    }

    @GetMapping("/{contestId}")
    @Operation(summary = "Get contest details by ID")
    public ResponseEntity<ContestResponse> getContest(@PathVariable Long contestId) {
        return ResponseEntity.ok(contestService.getContest(contestId));
    }

    @PostMapping("/{contestId}/register")
    @Operation(summary = "Register the authenticated user for a contest", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ContestRegistrationResponse> registerParticipant(
            @PathVariable Long contestId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contestService.registerParticipant(contestId, principal.getId()));
    }

    @GetMapping("/{contestId}/registrations")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all registered participants for a contest (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<ContestRegistrationResponse>> listRegistrations(@PathVariable Long contestId) {
        return ResponseEntity.ok(contestService.listRegistrations(contestId));
    }
}

