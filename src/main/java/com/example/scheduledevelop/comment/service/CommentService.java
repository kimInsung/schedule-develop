package com.example.scheduledevelop.comment.service;

import com.example.scheduledevelop.comment.dto.CommentCreateRequestDto;
import com.example.scheduledevelop.comment.dto.CommentResponseDto;
import com.example.scheduledevelop.comment.dto.CommentUpdateRequestDto;
import com.example.scheduledevelop.comment.entity.Comment;
import com.example.scheduledevelop.comment.repository.CommentRepository;
import com.example.scheduledevelop.common.exception.BadRequestException;
import com.example.scheduledevelop.common.exception.ForbiddenException;
import com.example.scheduledevelop.common.exception.NotFoundException;
import com.example.scheduledevelop.common.exception.UnauthorizedException;
import com.example.scheduledevelop.schedule.entity.Schedule;
import com.example.scheduledevelop.schedule.repository.ScheduleRepository;
import com.example.scheduledevelop.user.entity.User;
import com.example.scheduledevelop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * Business logic, manual input validation, and author ownership enforcement for Comment CRUD.
 */
@Service
@RequiredArgsConstructor
public class CommentService {

    private static final int MAX_CONTENTS_LENGTH = 500;

    private final CommentRepository commentRepository;
    private final ScheduleRepository scheduleRepository;
    private final UserRepository userRepository;

    /**
     * Creates a comment on an existing schedule for the currently authenticated session user.
     */
    @Transactional
    public CommentResponseDto createComment(Long scheduleId, Long loginUserId, CommentCreateRequestDto request) {
        validateAuthenticated(loginUserId);
        if (request == null) {
            throw new BadRequestException("요청 본문이 비어 있습니다.");
        }
        validateRequiredText(request.getContents(), "댓글 내용은 필수 입력값입니다.");

        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new NotFoundException("해당 일정을 찾을 수 없습니다."));
        User user = userRepository.findById(loginUserId)
                .orElseThrow(() -> new UnauthorizedException("유효하지 않은 로그인 세션입니다."));

        Comment savedComment = commentRepository.save(new Comment(user, schedule, request.getContents()));
        return CommentResponseDto.from(savedComment);
    }

    /**
     * Retrieves all comments of a schedule, oldest first. Author and schedule are fetched by the
     * repository's entity graph in a single query (N+1 prevention).
     */
    @Transactional(readOnly = true)
    public List<CommentResponseDto> findCommentsByScheduleId(Long scheduleId) {
        if (!scheduleRepository.existsById(scheduleId)) {
            throw new NotFoundException("해당 일정을 찾을 수 없습니다.");
        }
        return commentRepository.findAllByScheduleIdOrderByCreatedAtAscIdAsc(scheduleId).stream()
                .map(CommentResponseDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CommentResponseDto findCommentById(Long commentId) {
        return CommentResponseDto.from(findCommentOrThrow(commentId));
    }

    /**
     * Updates a comment after verifying authentication, existence, author ownership, and input.
     */
    @Transactional
    public CommentResponseDto updateComment(Long commentId, Long loginUserId, CommentUpdateRequestDto request) {
        Comment comment = findOwnedCommentOrThrow(commentId, loginUserId, "본인이 작성한 댓글만 수정할 수 있습니다.");

        if (request == null || request.getContents() == null) {
            throw new BadRequestException("댓글 내용은 필수 입력값입니다.");
        }
        validateRequiredText(request.getContents(), "댓글 내용은 공백일 수 없습니다.");

        comment.update(request.getContents());
        // Flush changes immediately so @LastModifiedDate reflects the updated timestamp in the DTO.
        commentRepository.flush();
        return CommentResponseDto.from(comment);
    }

    /**
     * Deletes a comment after verifying authentication, existence, and author ownership.
     */
    @Transactional
    public void deleteComment(Long commentId, Long loginUserId) {
        Comment comment = findOwnedCommentOrThrow(commentId, loginUserId, "본인이 작성한 댓글만 삭제할 수 있습니다.");
        commentRepository.delete(comment);
    }

    private Comment findCommentOrThrow(Long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException("해당 댓글을 찾을 수 없습니다."));
    }

    private Comment findOwnedCommentOrThrow(Long commentId, Long loginUserId, String forbiddenMessage) {
        validateAuthenticated(loginUserId);
        Comment comment = findCommentOrThrow(commentId);
        // Compare persisted author ID against session user ID to enforce ownership.
        if (!Objects.equals(comment.getUser().getId(), loginUserId)) {
            throw new ForbiddenException(forbiddenMessage);
        }
        return comment;
    }

    private void validateAuthenticated(Long loginUserId) {
        if (loginUserId == null) {
            throw new UnauthorizedException("로그인이 필요합니다.");
        }
    }

    private void validateRequiredText(String value, String blankMessage) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(blankMessage);
        }
        if (value.length() > MAX_CONTENTS_LENGTH) {
            throw new BadRequestException("댓글 내용은 500자 이하여야 합니다.");
        }
    }
}
