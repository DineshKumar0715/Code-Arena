package com.dinesh.codearena.repository;

import com.dinesh.codearena.entity.ContestRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link ContestRegistration} entities.
 */
public interface ContestRegistrationRepository extends JpaRepository<ContestRegistration, Long> {

    boolean existsByContestIdAndUserId(Long contestId, Long userId);

    Optional<ContestRegistration> findByContestIdAndUserId(Long contestId, Long userId);

    List<ContestRegistration> findByContestId(Long contestId);

    @Query("SELECT r FROM ContestRegistration r JOIN FETCH r.user WHERE r.contest.id = :contestId")
    List<ContestRegistration> findByContestIdWithUser(@Param("contestId") Long contestId);

    long countByContestId(Long contestId);
}
