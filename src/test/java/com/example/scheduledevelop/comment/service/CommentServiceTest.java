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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for CommentService business rules: 401/403/404/400 handling and author ownership.
 */
@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ScheduleRepository scheduleRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CommentService commentService;

    private User author;
    private Schedule schedule;
    private Comment comment;

    @BeforeEach
    void setUp() {
        author = new User("김인성", "insung@example.com", "encoded");
        ReflectionTestUtils.setField(author, "id", 1L);
        schedule = new Schedule(author, "제목", "내용");
        ReflectionTestUtils.setField(schedule, "id", 10L);
        comment = new Comment(author, schedule, "원본 댓글");
        ReflectionTestUtils.setField(comment, "id", 100L);
    }

    @Test
    void createCommentSavesWithSessionUserAndSchedule() {
        when(scheduleRepository.findById(10L)).thenReturn(Optional.of(schedule));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> {
            Comment saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });

        CommentResponseDto response = commentService.createComment(10L, 1L, new CommentCreateRequestDto("댓글"));

        assertEquals(100L, response.getId());
        assertEquals(10L, response.getScheduleId());
        assertEquals(1L, response.getUserId());
        assertEquals("김인성", response.getUsername());
        assertEquals("댓글", response.getContents());
    }

    @Test
    void createCommentRejectsMissingSessionBlankContentsAndMissingSchedule() {
        assertThrows(UnauthorizedException.class,
                () -> commentService.createComment(10L, null, new CommentCreateRequestDto("댓글")));
        assertThrows(BadRequestException.class,
                () -> commentService.createComment(10L, 1L, new CommentCreateRequestDto("   ")));
        assertThrows(BadRequestException.class,
                () -> commentService.createComment(10L, 1L, new CommentCreateRequestDto("a".repeat(501))));

        when(scheduleRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> commentService.createComment(99L, 1L, new CommentCreateRequestDto("댓글")));
        verify(commentRepository, never()).save(any());
    }

    @Test
    void findCommentsByScheduleReturns404WhenScheduleMissing() {
        when(scheduleRepository.existsById(99L)).thenReturn(false);
        assertThrows(NotFoundException.class, () -> commentService.findCommentsByScheduleId(99L));

        when(scheduleRepository.existsById(10L)).thenReturn(true);
        when(commentRepository.findAllByScheduleIdOrderByCreatedAtAscIdAsc(10L)).thenReturn(List.of(comment));
        List<CommentResponseDto> result = commentService.findCommentsByScheduleId(10L);
        assertEquals(1, result.size());
        assertEquals("원본 댓글", result.get(0).getContents());
    }

    @Test
    void findCommentByIdReturns404WhenMissing() {
        when(commentRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> commentService.findCommentById(404L));
    }

    @Test
    void updateCommentRequiresLoginExistenceAndOwnership() {
        assertThrows(UnauthorizedException.class,
                () -> commentService.updateComment(100L, null, new CommentUpdateRequestDto("수정")));

        when(commentRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> commentService.updateComment(404L, 1L, new CommentUpdateRequestDto("수정")));

        when(commentRepository.findById(100L)).thenReturn(Optional.of(comment));
        assertThrows(ForbiddenException.class,
                () -> commentService.updateComment(100L, 2L, new CommentUpdateRequestDto("수정")));
        assertEquals("원본 댓글", comment.getContents());
    }

    @Test
    void updateCommentRejectsMissingOrBlankContentsAndAppliesValidUpdate() {
        when(commentRepository.findById(100L)).thenReturn(Optional.of(comment));

        assertThrows(BadRequestException.class,
                () -> commentService.updateComment(100L, 1L, new CommentUpdateRequestDto(null)));
        assertThrows(BadRequestException.class,
                () -> commentService.updateComment(100L, 1L, new CommentUpdateRequestDto("  ")));
        assertEquals("원본 댓글", comment.getContents());

        CommentResponseDto response = commentService.updateComment(100L, 1L, new CommentUpdateRequestDto("수정된 댓글"));
        assertEquals("수정된 댓글", response.getContents());
        // flush() makes @LastModifiedDate visible in the returned DTO.
        verify(commentRepository).flush();
    }

    @Test
    void deleteCommentRequiresLoginExistenceAndOwnership() {
        assertThrows(UnauthorizedException.class, () -> commentService.deleteComment(100L, null));

        when(commentRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> commentService.deleteComment(404L, 1L));

        when(commentRepository.findById(100L)).thenReturn(Optional.of(comment));
        assertThrows(ForbiddenException.class, () -> commentService.deleteComment(100L, 2L));
        verify(commentRepository, never()).delete(any(Comment.class));

        commentService.deleteComment(100L, 1L);
        verify(commentRepository).delete(comment);
    }

    @Test
    void commentUpdateIgnoresNullContents() {
        comment.update(null);
        assertEquals("원본 댓글", comment.getContents());
    }
}
