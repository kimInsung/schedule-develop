package com.example.scheduledevelop.schedule.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for partial schedule update (PATCH /api/schedules/{scheduleId}).
 * Uses null-tolerant @Size only (no @NotBlank) so omitted PATCH fields remain null;
 * non-null blank checks and at-least-one-field validation are enforced in ScheduleService.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleUpdateRequestDto {

    @Size(max = 255, message = "할일 제목은 255자 이하여야 합니다.")
    private String title;

    @Size(max = 2000, message = "할일 내용은 2000자 이하여야 합니다.")
    private String contents;
}
