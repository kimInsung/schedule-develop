package com.example.scheduledevelop.comment.dto;

import com.example.scheduledevelop.comment.entity.Comment;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Standard comment response DTO containing comment details and non-sensitive author fields.
 */
@Getter
@AllArgsConstructor
public class CommentResponseDto {

    private final Long id;
    private final Long scheduleId;
    private final Long userId;
    private final String username;
    private final String contents;
    private final LocalDateTime createdAt;
    private final LocalDateTime modifiedAt;

    public static CommentResponseDto from(Comment comment) {
        return new CommentResponseDto(
                comment.getId(),
                comment.getSchedule().getId(),
                comment.getUser().getId(),
                comment.getUser().getUsername(),
                comment.getContents(),
                comment.getCreatedAt(),
                comment.getModifiedAt()
        );
    }
}
