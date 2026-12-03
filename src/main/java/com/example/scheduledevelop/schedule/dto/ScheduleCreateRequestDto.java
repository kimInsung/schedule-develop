package com.example.scheduledevelop.schedule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for creating a schedule (POST /api/schedules).
 * Enforces non-blank title and contents within entity/service length bounds.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleCreateRequestDto {

    @NotBlank(message = "할일 제목은 필수 입력값입니다.")
    @Size(max = 255, message = "할일 제목은 255자 이하여야 합니다.")
    private String title;

    @NotBlank(message = "할일 내용은 필수 입력값입니다.")
    @Size(max = 2000, message = "할일 내용은 2000자 이하여야 합니다.")
    private String contents;
}
