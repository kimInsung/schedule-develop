package com.example.scheduledevelop.schedule.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for creating a schedule (POST /api/schedules).
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleCreateRequestDto {

    private String title;
    private String contents;
}
