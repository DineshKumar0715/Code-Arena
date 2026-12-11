package com.dinesh.codearena.service;

import com.dinesh.codearena.dto.contest.ContestRegistrationResponse;
import com.dinesh.codearena.dto.contest.ContestResponse;
import com.dinesh.codearena.dto.contest.ContestStatus;
import com.dinesh.codearena.dto.contest.CreateContestRequest;
import com.dinesh.codearena.entity.Contest;
import com.dinesh.codearena.entity.ContestRegistration;
import com.dinesh.codearena.entity.User;
import com.dinesh.codearena.exception.BadRequestException;
import com.dinesh.codearena.exception.ContestWindowException;
import com.dinesh.codearena.exception.DuplicateResourceException;
import com.dinesh.codearena.exception.ResourceNotFoundException;
import com.dinesh.codearena.repository.ContestRegistrationRepository;
import com.dinesh.codearena.repository.ContestRepository;
import com.dinesh.codearena.repository.ProblemRepository;
import com.dinesh.codearena.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Manages coding contests and participant registrations.
 */
@Service
@RequiredArgsConstructor
public class ContestService {

    private static final int DEFAULT_PENALTY_MINUTES = 20;

    private final ContestRepository contestRepository;
    private final ProblemRepository problemRepository;
    private final ContestRegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final Clock clock = Clock.systemUTC();

    @Transactional
    public ContestResponse createContest(CreateContestRequest request, Long creatorUserId) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("Contest endTime must be after startTime");
        }

        User creator = userRepository.findById(creatorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Creator user not found with id: " + creatorUserId));

        Contest contest = Contest.builder()
                .title(request.title().trim())
                .description(request.description())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .penaltyMinutes(request.penaltyMinutes() != null ? request.penaltyMinutes() : DEFAULT_PENALTY_MINUTES)
                .createdBy(creator)
                .build();

        Contest saved = contestRepository.save(contest);
        return toContestResponse(saved, Instant.now(clock));
    }

    @Transactional(readOnly = true)
    public List<ContestResponse> listContests() {
        Instant now = Instant.now(clock);
        return contestRepository.findAllWithCreatorOrderByStartTimeDesc()
                .stream()
                .map(contest -> toContestResponse(contest, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public ContestResponse getContest(Long contestId) {
        Contest contest = findContestOrThrow(contestId);
        return toContestResponse(contest, Instant.now(clock));
    }

    @Transactional
    public ContestRegistrationResponse registerParticipant(Long contestId, Long userId) {
        Contest contest = findContestOrThrow(contestId);
        Instant now = Instant.now(clock);
        if (!now.isBefore(contest.getEndTime())) {
            throw new ContestWindowException("Registration is closed because the contest has ended");
        }

        if (registrationRepository.existsByContestIdAndUserId(contestId, userId)) {
            throw new DuplicateResourceException("User is already registered for contest " + contestId);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        ContestRegistration registration = ContestRegistration.builder()
                .contest(contest)
                .user(user)
                .build();

        ContestRegistration saved = registrationRepository.save(registration);
        return toRegistrationResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ContestRegistrationResponse> listRegistrations(Long contestId) {
        findContestOrThrow(contestId);
        return registrationRepository.findByContestIdWithUser(contestId)
                .stream()
                .map(this::toRegistrationResponse)
                .toList();
    }

    Contest findContestOrThrow(Long contestId) {
        return contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Contest not found with id: " + contestId));
    }

    private ContestResponse toContestResponse(Contest contest, Instant now) {
        int problemCount = (int) problemRepository.countByContestId(contest.getId());
        int registeredCount = (int) registrationRepository.countByContestId(contest.getId());
        return new ContestResponse(
                contest.getId(),
                contest.getTitle(),
                contest.getDescription(),
                contest.getStartTime(),
                contest.getEndTime(),
                contest.getPenaltyMinutes(),
                ContestStatus.fromWindow(contest.getStartTime(), contest.getEndTime(), now),
                contest.getCreatedBy().getUsername(),
                contest.getCreatedAt(),
                problemCount,
                registeredCount
        );
    }

    private ContestRegistrationResponse toRegistrationResponse(ContestRegistration registration) {
        return new ContestRegistrationResponse(
                registration.getId(),
                registration.getContest().getId(),
                registration.getUser().getId(),
                registration.getUser().getUsername(),
                registration.getRegisteredAt()
        );
    }
}

