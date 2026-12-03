package com.example.scheduledevelop.schedule.controller;

import com.example.scheduledevelop.common.auth.SessionConst;
import com.example.scheduledevelop.schedule.dto.ScheduleCreateRequestDto;
import com.example.scheduledevelop.schedule.dto.ScheduleResponseDto;
import com.example.scheduledevelop.schedule.dto.ScheduleUpdateRequestDto;
import com.example.scheduledevelop.schedule.service.ScheduleService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller handling schedule creation, retrieval, partial updates, and deletion.
 */
@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {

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
