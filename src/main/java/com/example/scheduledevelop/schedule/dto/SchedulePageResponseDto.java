package com.example.scheduledevelop.schedule.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Schedule item of the paged list (GET /api/schedules/page). Instantiated directly by the JPQL
 * constructor expression in ScheduleRepository, so the argument order must match that query.
 */
@Getter
@AllArgsConstructor
public class SchedulePageResponseDto {

    private final Long id;
    private final String title;
    private final String contents;
    private final long commentCount;
    private final String username;
    private final LocalDateTime createdAt;
    private final LocalDateTime modifiedAt;
}
