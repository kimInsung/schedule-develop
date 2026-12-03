package com.example.scheduledevelop.schedule.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for partial schedule update (PATCH /api/schedules/{scheduleId}).
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleUpdateRequestDto {

    private String title;
    private String contents;
}
