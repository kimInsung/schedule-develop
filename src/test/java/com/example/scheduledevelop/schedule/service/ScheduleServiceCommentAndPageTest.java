package com.example.scheduledevelop.schedule.service;

import com.example.scheduledevelop.comment.repository.CommentRepository;
import com.example.scheduledevelop.common.dto.PageResponseDto;
import com.example.scheduledevelop.common.exception.ForbiddenException;
import com.example.scheduledevelop.common.exception.NotFoundException;
import com.example.scheduledevelop.schedule.dto.SchedulePageResponseDto;
import com.example.scheduledevelop.schedule.entity.Schedule;
import com.example.scheduledevelop.schedule.repository.ScheduleRepository;
import com.example.scheduledevelop.user.entity.User;
import com.example.scheduledevelop.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the Lv 7 FK-safe schedule delete order and the Lv 8 paging service.
 */
@ExtendWith(MockitoExtension.class)
class ScheduleServiceCommentAndPageTest {

    @Mock
    private ScheduleRepository scheduleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CommentRepository commentRepository;

    private ScheduleService scheduleService;
    private Schedule schedule;

    @BeforeEach
    void setUp() {
        scheduleService = new ScheduleService(scheduleRepository, userRepository, commentRepository);
        User author = new User("김인성", "insung@example.com", "encoded");
        ReflectionTestUtils.setField(author, "id", 1L);
        schedule = new Schedule(author, "제목", "내용");
        ReflectionTestUtils.setField(schedule, "id", 10L);
    }

    @Test
    void deleteScheduleRemovesCommentsBeforeSchedule() {
        when(scheduleRepository.findById(10L)).thenReturn(Optional.of(schedule));

        scheduleService.deleteSchedule(10L, 1L);

        InOrder order = inOrder(commentRepository, scheduleRepository);
        order.verify(commentRepository).deleteAllByScheduleId(10L);
        order.verify(scheduleRepository).delete(schedule);
    }

    @Test
    void deleteScheduleDoesNotTouchCommentsWhenForbiddenOrMissing() {
        when(scheduleRepository.findById(10L)).thenReturn(Optional.of(schedule));
        assertThrows(ForbiddenException.class, () -> scheduleService.deleteSchedule(10L, 2L));

        when(scheduleRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> scheduleService.deleteSchedule(404L, 1L));

        verifyNoInteractions(commentRepository);
        verify(scheduleRepository, never()).delete(any(Schedule.class));
    }

    @Test
    void findSchedulePageIgnoresClientSortAndWrapsPageMetadata() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 3, 12, 0);
        SchedulePageResponseDto item = new SchedulePageResponseDto(2L, "t", "c", 3L, "김인성", now, now);
        Pageable requested = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "password"));
        when(scheduleRepository.findSchedulePage(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(1, 5), 6));

        PageResponseDto<SchedulePageResponseDto> result = scheduleService.findSchedulePage(requested);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(scheduleRepository).findSchedulePage(captor.capture());
        assertEquals(1, captor.getValue().getPageNumber());
        assertEquals(5, captor.getValue().getPageSize());
        // Sort is fixed in the JPQL (modifiedAt desc); the repository must never receive client sort.
        assertTrue(captor.getValue().getSort().isUnsorted());

        assertEquals(1, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(6L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertEquals(false, result.isFirst());
        assertEquals(true, result.isLast());
        assertEquals(3L, result.getContent().get(0).getCommentCount());
    }
}
