package com.example.scheduledevelop.comment.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for updating a comment (PATCH /api/comments/{commentId}).
 * Uses null-tolerant @Size only (no @NotBlank) so an omitted field stays null;
 * the required/blank checks are enforced in CommentService, consistent with ScheduleService.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CommentUpdateRequestDto {

    @Size(max = 500, message = "댓글 내용은 500자 이하여야 합니다.")
    private String contents;
}
