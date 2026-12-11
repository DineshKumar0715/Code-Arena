package com.dinesh.codearena.repository;

import com.dinesh.codearena.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Submission} entities.
 */
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Optional<Submission> findByIdempotencyKey(String idempotencyKey);

    List<Submission> findByContestIdOrderBySubmittedAtAsc(Long contestId);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.user
            JOIN FETCH s.problem
            WHERE s.contest.id = :contestId
            ORDER BY s.submittedAt ASC, s.id ASC
            """)
    List<Submission> findByContestIdWithDetailsOrderBySubmittedAtAsc(@Param("contestId") Long contestId);

    List<Submission> findByContestIdAndUserIdOrderBySubmittedAtDesc(Long contestId, Long userId);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.user
            JOIN FETCH s.problem
            WHERE s.contest.id = :contestId
              AND s.user.id = :userId
            ORDER BY s.submittedAt DESC, s.id DESC
            """)
    List<Submission> findByContestIdAndUserIdWithDetailsOrderBySubmittedAtDesc(
            @Param("contestId") Long contestId,
            @Param("userId") Long userId
    );
}
