package com.dinesh.codearena.repository;

import com.dinesh.codearena.entity.Contest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Spring Data JPA repository for {@link Contest} entities.
 */
public interface ContestRepository extends JpaRepository<Contest, Long> {

    @Query("SELECT c FROM Contest c JOIN FETCH c.createdBy ORDER BY c.startTime DESC")
    List<Contest> findAllWithCreatorOrderByStartTimeDesc();
}
