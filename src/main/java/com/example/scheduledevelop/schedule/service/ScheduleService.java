package com.example.scheduledevelop.schedule.service;

import com.example.scheduledevelop.comment.repository.CommentRepository;
import com.example.scheduledevelop.common.dto.PageResponseDto;
import com.example.scheduledevelop.common.exception.BadRequestException;
import com.example.scheduledevelop.common.exception.ForbiddenException;
import com.example.scheduledevelop.common.exception.NotFoundException;
import com.example.scheduledevelop.common.exception.UnauthorizedException;
import com.example.scheduledevelop.schedule.dto.ScheduleCreateRequestDto;
import com.example.scheduledevelop.schedule.dto.SchedulePageResponseDto;
import com.example.scheduledevelop.schedule.dto.ScheduleResponseDto;
import com.example.scheduledevelop.schedule.dto.ScheduleUpdateRequestDto;
import com.example.scheduledevelop.schedule.entity.Schedule;
import com.example.scheduledevelop.schedule.repository.ScheduleRepository;
import com.example.scheduledevelop.user.entity.User;
import com.example.scheduledevelop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * Business logic, manual input validation, and author ownership enforcement for Schedule CRUD.
 */
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private static final int MAX_TITLE_LENGTH = 255;
    private static final int MAX_CONTENTS_LENGTH = 2000;

    private final ScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;

    /**
     * Creates a schedule associated with the currently authenticated session user.
     */
    @Transactional
    public ScheduleResponseDto createSchedule(Long loginUserId, ScheduleCreateRequestDto request) {
        validateAuthenticated(loginUserId);
        if (request == null) {
            throw new BadRequestException("요청 본문이 비어 있습니다.");
        }

        validateRequiredText(
                request.getTitle(),
                MAX_TITLE_LENGTH,
                "할일 제목은 필수 입력값입니다.",
                "할일 제목은 255자 이하여야 합니다."
        );
        validateRequiredText(
                request.getContents(),
                MAX_CONTENTS_LENGTH,
                "할일 내용은 필수 입력값입니다.",
                "할일 내용은 2000자 이하여야 합니다."
        );

        User user = userRepository.findById(loginUserId)
                .orElseThrow(() -> new UnauthorizedException("유효하지 않은 로그인 세션입니다."));

        Schedule schedule = new Schedule(user, request.getTitle(), request.getContents());
        Schedule savedSchedule = scheduleRepository.save(schedule);
        return ScheduleResponseDto.from(savedSchedule);
    }

    /**
     * Retrieves one page of schedules (title, contents, commentCount, username, timestamps) via a single
     * projection query. Only page number/size are taken from the Pageable; ordering is fixed to
     * modifiedAt DESC inside the repository query (client sort input is intentionally ignored).
     */
    @Transactional(readOnly = true)
    public PageResponseDto<SchedulePageResponseDto> findSchedulePage(Pageable pageable) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageResponseDto.from(scheduleRepository.findSchedulePage(unsorted));
    }

    /**
     * Retrieves all schedules ordered by modifiedAt descending with authoring users eagerly fetched.
     */
    @Transactional(readOnly = true)
    public List<ScheduleResponseDto> findAllSchedules() {
        return scheduleRepository.findAllByOrderByModifiedAtDesc().stream()
                .map(ScheduleResponseDto::from)
                .toList();
    }

    /**
     * Retrieves a single schedule by ID, throwing 404 Not Found if absent.
     */
    @Transactional(readOnly = true)
    public ScheduleResponseDto findScheduleById(Long scheduleId) {
        Schedule schedule = findScheduleOrThrow(scheduleId);
        return ScheduleResponseDto.from(schedule);
    }

    /**
     * Partially updates a schedule after verifying authentication, existence, ownership,
     * and non-blank constraints for any provided fields.
     */
    @Transactional
    public ScheduleResponseDto updateSchedule(Long scheduleId, Long loginUserId, ScheduleUpdateRequestDto request) {
        Schedule schedule = findOwnedScheduleOrThrow(
                scheduleId,
                loginUserId,
                "본인이 작성한 일정만 수정할 수 있습니다."
        );

        if (request == null || (request.getTitle() == null && request.getContents() == null)) {
            throw new BadRequestException("수정할 항목을 최소 하나 이상 입력해야 합니다.");
        }

        if (request.getTitle() != null) {
            validateRequiredText(
                    request.getTitle(),
                    MAX_TITLE_LENGTH,
                    "할일 제목은 공백일 수 없습니다.",
                    "할일 제목은 255자 이하여야 합니다."
            );
        }
        if (request.getContents() != null) {
            validateRequiredText(
                    request.getContents(),
                    MAX_CONTENTS_LENGTH,
                    "할일 내용은 공백일 수 없습니다.",
                    "할일 내용은 2000자 이하여야 합니다."
            );
        }

        schedule.update(request.getTitle(), request.getContents());
        // Flush changes immediately so @LastModifiedDate reflects the updated timestamp in the DTO.
        scheduleRepository.flush();
        return ScheduleResponseDto.from(schedule);
    }

    /**
     * Deletes a schedule after verifying authentication, existence, and author ownership.
     */
    @Transactional
    public void deleteSchedule(Long scheduleId, Long loginUserId) {
        Schedule schedule = findOwnedScheduleOrThrow(
                scheduleId,
                loginUserId,
                "본인이 작성한 일정만 삭제할 수 있습니다."
        );
        // FK-safe order: comments reference the schedule, so remove them before the schedule itself.
        commentRepository.deleteAllByScheduleId(scheduleId);
        scheduleRepository.delete(schedule);
    }

    private Schedule findScheduleOrThrow(Long scheduleId) {
        return scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new NotFoundException("해당 일정을 찾을 수 없습니다."));
    }

    private Schedule findOwnedScheduleOrThrow(Long scheduleId, Long loginUserId, String forbiddenMessage) {
        validateAuthenticated(loginUserId);
        Schedule schedule = findScheduleOrThrow(scheduleId);
        // Compare persisted author ID against session user ID to enforce ownership.
        if (!Objects.equals(schedule.getUser().getId(), loginUserId)) {
            throw new ForbiddenException(forbiddenMessage);
        }
        return schedule;
    }

    private void validateAuthenticated(Long loginUserId) {
        if (loginUserId == null) {
            throw new UnauthorizedException("로그인이 필요합니다.");
        }
    }

    private void validateRequiredText(String value, int maxLength, String blankMessage, String lengthMessage) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(blankMessage);
        }
        if (value.length() > maxLength) {
            throw new BadRequestException(lengthMessage);
        }
    }
}
