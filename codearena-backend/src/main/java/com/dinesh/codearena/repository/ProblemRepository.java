package com.dinesh.codearena.repository;

import com.dinesh.codearena.entity.Problem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Problem} entities.
 */
public interface ProblemRepository extends JpaRepository<Problem, Long> {

    List<Problem> findByContestIdOrderByCodeAsc(Long contestId);

    Optional<Problem> findByContestIdAndCode(Long contestId, String code);

    boolean existsByContestIdAndCode(Long contestId, String code);

    long countByContestId(Long contestId);
}
