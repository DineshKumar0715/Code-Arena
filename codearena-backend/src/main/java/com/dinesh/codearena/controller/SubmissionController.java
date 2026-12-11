package com.dinesh.codearena.controller;

import com.dinesh.codearena.dto.submission.SubmissionResponse;
import com.dinesh.codearena.dto.submission.SubmitCodeRequest;
import com.dinesh.codearena.entity.Role;
import com.dinesh.codearena.security.CustomUserDetails;
import com.dinesh.codearena.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Submissions", description = "Idempotent code submissions and verdict history")
@SecurityRequirement(name = "bearerAuth")
public class SubmissionController {

    private final SubmissionService submissionService;

    @PostMapping("/contests/{contestId}/submissions")
    @Operation(summary = "Submit a solution for a contest problem (supports Idempotency-Key header or body field)")
    public ResponseEntity<SubmissionResponse> submit(
            @PathVariable Long contestId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody SubmitCodeRequest request,
            @AuthenticationPrincipal CustomUserDetails principal) {
        SubmissionResponse response = submissionService.submit(
                contestId,
                principal.getId(),
                request,
                idempotencyKey
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/contests/{contestId}/submissions")
    @Operation(summary = "List submissions for a contest (participants see their own; admins see all)")
    public ResponseEntity<List<SubmissionResponse>> listSubmissions(
            @PathVariable Long contestId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        return ResponseEntity.ok(submissionService.listSubmissions(contestId, principal.getId(), isAdmin));
    }

    @GetMapping("/submissions/{submissionId}")
    @Operation(summary = "Get a submission by ID (owner or ADMIN)")
    public ResponseEntity<SubmissionResponse> getSubmission(
            @PathVariable Long submissionId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        return ResponseEntity.ok(submissionService.getSubmission(submissionId, principal.getId(), isAdmin));
    }
}

