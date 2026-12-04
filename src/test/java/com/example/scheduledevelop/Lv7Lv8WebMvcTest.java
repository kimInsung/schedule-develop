package com.example.scheduledevelop;

import com.example.scheduledevelop.comment.controller.CommentController;
import com.example.scheduledevelop.comment.dto.CommentResponseDto;
import com.example.scheduledevelop.comment.service.CommentService;
import com.example.scheduledevelop.common.auth.SessionConst;
import com.example.scheduledevelop.common.dto.PageResponseDto;
import com.example.scheduledevelop.common.exception.ForbiddenException;
import com.example.scheduledevelop.common.exception.NotFoundException;
import com.example.scheduledevelop.schedule.controller.ScheduleController;
import com.example.scheduledevelop.schedule.dto.SchedulePageResponseDto;
import com.example.scheduledevelop.schedule.dto.ScheduleResponseDto;
import com.example.scheduledevelop.schedule.service.ScheduleService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * WebMvc slice tests for Lv 7 (comments) and Lv 8 (schedule paging): LoginCheckFilter whitelist,
 * Bean Validation 400s via GlobalExceptionHandler, status codes, and default Pageable handling.
 * No database is involved (services are mocked).
 */
@WebMvcTest({CommentController.class, ScheduleController.class})
class Lv7Lv8WebMvcTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 3, 12, 45);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentService commentService;

    @MockitoBean
    private ScheduleService scheduleService;

    private MockHttpSession loginSession(Long userId) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionConst.LOGIN_USER_ID, userId);
        return session;
    }

    private CommentResponseDto sampleComment(String contents) {
        return new CommentResponseDto(1L, 10L, 1L, "김인성", contents, NOW, NOW);
    }

    // ---------- LoginCheckFilter whitelist ----------

    @Test
    void commentReadEndpointsArePublicWithoutSession() throws Exception {
        when(commentService.findCommentsByScheduleId(10L)).thenReturn(List.of(sampleComment("댓글")));
        when(commentService.findCommentById(1L)).thenReturn(sampleComment("댓글"));

        mockMvc.perform(get("/api/schedules/10/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].scheduleId").value(10))
                .andExpect(jsonPath("$[0].userId").value(1))
                .andExpect(jsonPath("$[0].username").value("김인성"))
                .andExpect(jsonPath("$[0].contents").value("댓글"))
                .andExpect(jsonPath("$[0].createdAt").exists())
                .andExpect(jsonPath("$[0].modifiedAt").exists());

        mockMvc.perform(get("/api/comments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void commentWriteEndpointsReturn401WithoutSession() throws Exception {
        String body = "{\"contents\":\"댓글\"}";

        mockMvc.perform(post("/api/schedules/10/comments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
        mockMvc.perform(patch("/api/comments/1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(delete("/api/comments/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(commentService);
    }

    @Test
    void whitelistIsExactAndDoesNotOpenNestedOrNonNumericCommentPaths() throws Exception {
        // Not matching ^/api/comments/\d+$ nor ^/api/schedules/\d+/comments$ -> still requires a session.
        mockMvc.perform(get("/api/comments"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/comments/abc"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/comments/1/extra"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/schedules/10/comments/extra"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Comment Bean Validation / status codes ----------

    @Test
    void createCommentValidatesContentsAndReturns201() throws Exception {
        MockHttpSession session = loginSession(1L);

        mockMvc.perform(post("/api/schedules/10/comments")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contents\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(containsString("contents:")));

        mockMvc.perform(post("/api/schedules/10/comments")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("contents:")));

        mockMvc.perform(post("/api/schedules/10/comments")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contents\":\"" + "a".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("contents:")));
        verifyNoInteractions(commentService);

        when(commentService.createComment(eq(10L), eq(1L), any())).thenReturn(sampleComment("댓글"));
        mockMvc.perform(post("/api/schedules/10/comments")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contents\":\"댓글\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contents").value("댓글"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void createCommentOnMissingScheduleReturns404() throws Exception {
        when(commentService.createComment(eq(99L), eq(1L), any()))
                .thenThrow(new NotFoundException("해당 일정을 찾을 수 없습니다."));

        mockMvc.perform(post("/api/schedules/99/comments")
                        .session(loginSession(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contents\":\"댓글\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void updateCommentAllowsNullTolerantPatchDtoButRejectsTooLongContents() throws Exception {
        MockHttpSession session = loginSession(1L);

        // Empty PATCH body passes Bean Validation (no @NotBlank) and is rejected by the service instead.
        when(commentService.updateComment(eq(1L), eq(1L), any()))
                .thenReturn(sampleComment("수정된 댓글"));
        mockMvc.perform(patch("/api/comments/1")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/comments/1")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contents\":\"" + "a".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("contents:")));
    }

    @Test
    void updateAndDeleteCommentPropagateForbiddenAndNotFound() throws Exception {
        MockHttpSession session = loginSession(2L);
        when(commentService.updateComment(eq(1L), eq(2L), any()))
                .thenThrow(new ForbiddenException("본인이 작성한 댓글만 수정할 수 있습니다."));
        when(commentService.updateComment(eq(404L), eq(2L), any()))
                .thenThrow(new NotFoundException("해당 댓글을 찾을 수 없습니다."));
        org.mockito.Mockito.doThrow(new ForbiddenException("본인이 작성한 댓글만 삭제할 수 있습니다."))
                .when(commentService).deleteComment(1L, 2L);
        org.mockito.Mockito.doThrow(new NotFoundException("해당 댓글을 찾을 수 없습니다."))
                .when(commentService).deleteComment(404L, 2L);

        mockMvc.perform(patch("/api/comments/1").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"contents\":\"x\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
        mockMvc.perform(patch("/api/comments/404").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"contents\":\"x\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/comments/1").session(session))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/comments/404").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteCommentReturns204ForOwner() throws Exception {
        mockMvc.perform(delete("/api/comments/1").session(loginSession(1L)))
                .andExpect(status().isNoContent());
        verify(commentService).deleteComment(1L, 1L);
    }

    // ---------- Lv 8: GET /api/schedules/page ----------

    private PageResponseDto<SchedulePageResponseDto> samplePage() {
        SchedulePageResponseDto item = new SchedulePageResponseDto(2L, "두 번째 일정", "내용", 3L, "김인성", NOW, NOW);
        return new PageResponseDto<>(List.of(item), 0, 10, 1L, 1, true, true);
    }

    @Test
    void schedulePageIsPublicUsesDefaultPageableAndMirrorsReadmeShape() throws Exception {
        when(scheduleService.findSchedulePage(any())).thenReturn(samplePage());

        mockMvc.perform(get("/api/schedules/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(2))
                .andExpect(jsonPath("$.content[0].title").value("두 번째 일정"))
                .andExpect(jsonPath("$.content[0].contents").value("내용"))
                .andExpect(jsonPath("$.content[0].commentCount").value(3))
                .andExpect(jsonPath("$.content[0].username").value("김인성"))
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.content[0].modifiedAt").exists())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(scheduleService).findSchedulePage(captor.capture());
        Pageable pageable = captor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("modifiedAt").getDirection());
    }

    @Test
    void schedulePageHonoursPageAndSizeParameters() throws Exception {
        when(scheduleService.findSchedulePage(any())).thenReturn(samplePage());

        mockMvc.perform(get("/api/schedules/page").param("page", "2").param("size", "5"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(scheduleService).findSchedulePage(captor.capture());
        assertEquals(2, captor.getValue().getPageNumber());
        assertEquals(5, captor.getValue().getPageSize());
    }

    @Test
    void schedulePageRejectsInvalidPagingParametersWith400() throws Exception {
        mockMvc.perform(get("/api/schedules/page").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
        mockMvc.perform(get("/api/schedules/page").param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/schedules/page").param("size", "-5"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/schedules/page").param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/schedules/page").param("page", "abc"))
                .andExpect(status().isBadRequest());

        verify(scheduleService, never()).findSchedulePage(any());
    }

    @Test
    void pageLiteralMappingDoesNotCollideWithScheduleIdMapping() throws Exception {
        when(scheduleService.findSchedulePage(any())).thenReturn(samplePage());
        when(scheduleService.findScheduleById(1L))
                .thenReturn(new ScheduleResponseDto(1L, 1L, "김인성", "제목", "내용", NOW, NOW));

        mockMvc.perform(get("/api/schedules/page")).andExpect(status().isOk());
        verify(scheduleService, never()).findScheduleById(any());

        mockMvc.perform(get("/api/schedules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        verify(scheduleService).findScheduleById(1L);
    }
}
