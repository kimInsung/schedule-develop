package com.example.scheduledevelop.comment.repository;

import com.example.scheduledevelop.comment.entity.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for Comment persistence.
 * Reads fetch the author (and schedule reference) in the same query to prevent N+1 queries,
 * and bulk deletes let services remove comments before their parent rows to avoid FK violations.
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /**
     * Retrieves a schedule's comments oldest-first (conversation order) with author and schedule
     * fetched in one query so DTO mapping never triggers per-comment lazy loading.
     */
    @EntityGraph(attributePaths = {"user", "schedule"})
    List<Comment> findAllByScheduleIdOrderByCreatedAtAscIdAsc(Long scheduleId);

    /**
     * Retrieves a comment by ID with author and schedule fetched to prevent lazy-loading failures.
     */
    @Override
    @EntityGraph(attributePaths = {"user", "schedule"})
    Optional<Comment> findById(Long id);

    /**
     * Deletes every comment on the given schedule (must run before the schedule itself is deleted).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Comment c where c.schedule.id = :scheduleId")
    void deleteAllByScheduleId(@Param("scheduleId") Long scheduleId);

    /**
     * Deletes every comment placed on schedules owned by the given user. A subselect is used because
     * JPQL bulk deletes do not allow implicit joins.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Comment c where c.schedule.id in (select s.id from Schedule s where s.user.id = :userId)")
    void deleteAllByScheduleUserId(@Param("userId") Long userId);

    /**
     * Deletes every comment written by the given user.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Comment c where c.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
