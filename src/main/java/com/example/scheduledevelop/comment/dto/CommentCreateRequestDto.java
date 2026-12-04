package com.example.scheduledevelop.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for creating a comment (POST /api/schedules/{scheduleId}/comments).
 * Enforces non-blank contents within the service length bound.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CommentCreateRequestDto {

    @NotBlank(message = "댓글 내용은 필수 입력값입니다.")
    @Size(max = 500, message = "댓글 내용은 500자 이하여야 합니다.")
    private String contents;
}
