package com.dinesh.codearena.controller;

import com.dinesh.codearena.dto.problem.CreateProblemRequest;
import com.dinesh.codearena.dto.problem.ProblemResponse;
import com.dinesh.codearena.service.ProblemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/contests/{contestId}/problems")
@RequiredArgsConstructor
@Tag(name = "Problems", description = "Manage and read contest problems")
public class ProblemController {

    private final ProblemService problemService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a problem to a contest (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ProblemResponse> addProblem(
            @PathVariable Long contestId,
            @Valid @RequestBody CreateProblemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(problemService.addProblem(contestId, request));
    }

    @GetMapping
    @Operation(summary = "List contest problems ordered by problem code")
    public ResponseEntity<List<ProblemResponse>> listProblems(@PathVariable Long contestId) {
        return ResponseEntity.ok(problemService.listProblems(contestId));
    }

    @GetMapping("/{problemId}")
    @Operation(summary = "Get a specific problem in a contest")
    public ResponseEntity<ProblemResponse> getProblem(
            @PathVariable Long contestId,
            @PathVariable Long problemId) {
        return ResponseEntity.ok(problemService.getProblem(contestId, problemId));
    }
}

