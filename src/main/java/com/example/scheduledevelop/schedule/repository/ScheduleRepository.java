package com.example.scheduledevelop.schedule.repository;

import com.example.scheduledevelop.schedule.entity.Schedule;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for Schedule persistence with eager User fetching to prevent N+1 queries.
 */
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    /**
     * Retrieves all schedules ordered by modifiedAt descending while fetching authoring User in one query.
     */
    @EntityGraph(attributePaths = {"user"})
    List<Schedule> findAllByOrderByModifiedAtDesc();

    /**
     * Retrieves a schedule by ID with its authoring User fetched to prevent lazy-loading failures.
     */
    @Override
    @EntityGraph(attributePaths = {"user"})
    Optional<Schedule> findById(Long id);
}
