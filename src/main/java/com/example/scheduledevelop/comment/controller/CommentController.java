package com.example.scheduledevelop.comment.controller;

import com.example.scheduledevelop.comment.dto.CommentCreateRequestDto;
import com.example.scheduledevelop.comment.dto.CommentResponseDto;
import com.example.scheduledevelop.comment.dto.CommentUpdateRequestDto;
import com.example.scheduledevelop.comment.service.CommentService;
import com.example.scheduledevelop.common.auth.SessionConst;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller handling comment creation, retrieval, update, and deletion.
 * Creation/listing live under the parent schedule URI; single-comment operations use /api/comments.
 */
@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping("/api/schedules/{scheduleId}/comments")
    public ResponseEntity<CommentResponseDto> createComment(
            @PathVariable Long scheduleId,
            @Valid @RequestBody CommentCreateRequestDto request,
            HttpServletRequest httpServletRequest
    ) {
        Long loginUserId = extractLoginUserId(httpServletRequest);
        CommentResponseDto response = commentService.createComment(scheduleId, loginUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/schedules/{scheduleId}/comments")
    public ResponseEntity<List<CommentResponseDto>> getComments(@PathVariable Long scheduleId) {
        return ResponseEntity.ok(commentService.findCommentsByScheduleId(scheduleId));
    }

    @GetMapping("/api/comments/{commentId}")
    public ResponseEntity<CommentResponseDto> getComment(@PathVariable Long commentId) {
        return ResponseEntity.ok(commentService.findCommentById(commentId));
    }

    @PatchMapping("/api/comments/{commentId}")
    public ResponseEntity<CommentResponseDto> updateComment(
            @PathVariable Long commentId,
            @Valid @RequestBody CommentUpdateRequestDto request,
            HttpServletRequest httpServletRequest
    ) {
        Long loginUserId = extractLoginUserId(httpServletRequest);
        CommentResponseDto response = commentService.updateComment(commentId, loginUserId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/api/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long commentId,
            HttpServletRequest httpServletRequest
    ) {
        Long loginUserId = extractLoginUserId(httpServletRequest);
        commentService.deleteComment(commentId, loginUserId);
        return ResponseEntity.noContent().build();
    }

    private Long extractLoginUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object attribute = session.getAttribute(SessionConst.LOGIN_USER_ID);
        return attribute instanceof Long userId ? userId : null;
    }
}
