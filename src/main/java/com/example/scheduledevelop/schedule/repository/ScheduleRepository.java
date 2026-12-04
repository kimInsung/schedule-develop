package com.example.scheduledevelop.schedule.repository;

import com.example.scheduledevelop.schedule.dto.SchedulePageResponseDto;
import com.example.scheduledevelop.schedule.entity.Schedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * Retrieves one page of schedules in a SINGLE query: author name is joined and the comment count
     * is a correlated scalar subquery, so no per-schedule lazy loading (N+1) happens. A subquery is
     * used instead of left join + group by to avoid grouping on the TEXT contents column.
     * Ordering is fixed here (modifiedAt desc, id desc as a stable tiebreaker) and the caller passes
     * an unsorted Pageable, so a client-supplied "sort" parameter can never reach the JPQL.
     * The separate countQuery keeps the total count independent of the projection.
     */
    @Query(value = """
            select new com.example.scheduledevelop.schedule.dto.SchedulePageResponseDto(
                s.id, s.title, s.contents,
                (select count(c) from Comment c where c.schedule = s),
                u.username, s.createdAt, s.modifiedAt)
            from Schedule s join s.user u
            order by s.modifiedAt desc, s.id desc
            """,
            countQuery = "select count(s) from Schedule s")
    Page<SchedulePageResponseDto> findSchedulePage(Pageable pageable);

    /**
     * Bulk-deletes all schedules of a user (callers must delete their comments first to satisfy the FK).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Schedule s where s.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
