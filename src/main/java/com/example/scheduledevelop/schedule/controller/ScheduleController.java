package com.example.scheduledevelop.schedule.controller;

import com.example.scheduledevelop.common.auth.SessionConst;
import com.example.scheduledevelop.common.dto.PageResponseDto;
import com.example.scheduledevelop.common.exception.BadRequestException;
import com.example.scheduledevelop.schedule.dto.ScheduleCreateRequestDto;
import com.example.scheduledevelop.schedule.dto.SchedulePageResponseDto;
import com.example.scheduledevelop.schedule.dto.ScheduleResponseDto;
import com.example.scheduledevelop.schedule.dto.ScheduleUpdateRequestDto;
import com.example.scheduledevelop.schedule.service.ScheduleService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller handling schedule creation, retrieval, partial updates, and deletion.
 */
@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ScheduleService scheduleService;

    @PostMapping
    public ResponseEntity<ScheduleResponseDto> createSchedule(
            @Valid @RequestBody ScheduleCreateRequestDto request,
            HttpServletRequest httpServletRequest
    ) {
        Long loginUserId = extractLoginUserId(httpServletRequest);
        ScheduleResponseDto response = scheduleService.createSchedule(loginUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ScheduleResponseDto>> getAllSchedules() {
        return ResponseEntity.ok(scheduleService.findAllSchedules());
    }

    /**
     * Paged schedule list. The literal "/page" mapping takes precedence over "/{scheduleId}".
     * Spring Data silently corrects invalid page/size values, so the raw parameters are checked
     * here to honour the documented 400 Bad Request.
     */
    @GetMapping("/page")
    public ResponseEntity<PageResponseDto<SchedulePageResponseDto>> getSchedulePage(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @PageableDefault(size = 10, sort = "modifiedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        if (page != null && page < 0) {
            throw new BadRequestException("page는 0 이상이어야 합니다.");
        }
        if (size != null && (size <= 0 || size > MAX_PAGE_SIZE)) {
            throw new BadRequestException("size는 1 이상 " + MAX_PAGE_SIZE + " 이하여야 합니다.");
        }
        return ResponseEntity.ok(scheduleService.findSchedulePage(pageable));
    }

    @GetMapping("/{scheduleId}")
    public ResponseEntity<ScheduleResponseDto> getSchedule(@PathVariable Long scheduleId) {
        return ResponseEntity.ok(scheduleService.findScheduleById(scheduleId));
    }

    @PatchMapping("/{scheduleId}")
    public ResponseEntity<ScheduleResponseDto> updateSchedule(
            @PathVariable Long scheduleId,
            @Valid @RequestBody ScheduleUpdateRequestDto request,
            HttpServletRequest httpServletRequest
    ) {
        Long loginUserId = extractLoginUserId(httpServletRequest);
        ScheduleResponseDto response = scheduleService.updateSchedule(scheduleId, loginUserId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{scheduleId}")
    public ResponseEntity<Void> deleteSchedule(
            @PathVariable Long scheduleId,
            HttpServletRequest httpServletRequest
    ) {
        Long loginUserId = extractLoginUserId(httpServletRequest);
        scheduleService.deleteSchedule(scheduleId, loginUserId);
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
