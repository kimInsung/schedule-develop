package com.example.scheduledevelop;

import com.example.scheduledevelop.common.auth.SessionConst;
import com.example.scheduledevelop.common.exception.UnauthorizedException;
import com.example.scheduledevelop.schedule.controller.ScheduleController;
import com.example.scheduledevelop.schedule.dto.ScheduleResponseDto;
import com.example.scheduledevelop.schedule.service.ScheduleService;
import com.example.scheduledevelop.user.controller.AuthController;
import com.example.scheduledevelop.user.controller.UserController;
import com.example.scheduledevelop.user.dto.UserResponseDto;
import com.example.scheduledevelop.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * WebMvc slice tests verifying Bean Validation (@Valid), GlobalExceptionHandler ErrorResponse format,
 * and preserved session filtering across User, Auth, and Schedule controllers.
 */
@WebMvcTest({UserController.class, AuthController.class, ScheduleController.class})
class Lv5ValidationWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ScheduleService scheduleService;

    @Test
    void signupRejectsInvalidInputsWithDeterministicFieldErrors() throws Exception {
        String body = """
                {
                  "username": " ",
                  "email": "not-an-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/users/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(allOf(
                        containsString("email:"),
                        containsString("password:"),
                        containsString("username:")
                )));

        verifyNoInteractions(userService);
    }

    @Test
    void signupRejectsMalformedJsonWith400ErrorResponse() throws Exception {
        mockMvc.perform(post("/api/users/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void loginValidatesRequiredFieldsAndAllowsShortPasswordToReachServiceAuth() throws Exception {
        mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "bad-email",
                                  "password": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(allOf(
                        containsString("email:"),
                        containsString("password:")
                )));

        when(userService.login(any()))
                .thenThrow(new UnauthorizedException("이메일 또는 비밀번호가 일치하지 않습니다."));

        mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "insung@example.com",
                                  "password": "1234"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void updateUserAllowsPartialPayloadAndRejectsInvalidEmailFormat() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionConst.LOGIN_USER_ID, 1L);

        LocalDateTime now = LocalDateTime.now();
        when(userService.updateUser(eq(1L), eq(1L), any()))
                .thenReturn(new UserResponseDto(1L, "김인성_수정", "insung@example.com", now, now));

        mockMvc.perform(patch("/api/users/1")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "김인성_수정"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("김인성_수정"));

        verify(userService).updateUser(eq(1L), eq(1L), any());

        mockMvc.perform(patch("/api/users/1")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("email:")));
    }

    @Test
    void createAndUpdateScheduleValidateConstraintsAndPreserveSessionFilter() throws Exception {
        // Unauthenticated call must still be blocked by LoginCheckFilter with 401.
        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "contents": ""
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionConst.LOGIN_USER_ID, 1L);

        mockMvc.perform(post("/api/schedules")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "   ",
                                  "contents": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(allOf(
                        containsString("contents:"),
                        containsString("title:")
                )));

        LocalDateTime now = LocalDateTime.now();
        when(scheduleService.updateSchedule(eq(1L), eq(1L), any()))
                .thenReturn(new ScheduleResponseDto(1L, 1L, "김인성", "수정 제목", "원본 내용", now, now));

        mockMvc.perform(patch("/api/schedules/1")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "수정 제목"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("수정 제목"));

        String tooLongTitle = "a".repeat(256);
        mockMvc.perform(patch("/api/schedules/1")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + tooLongTitle + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("title:")));
    }
}
