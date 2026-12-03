package com.example.scheduledevelop.user.controller;

import com.example.scheduledevelop.common.auth.SessionConst;
import com.example.scheduledevelop.common.exception.UnauthorizedException;
import com.example.scheduledevelop.user.dto.LoginRequestDto;
import com.example.scheduledevelop.user.dto.LoginResponseDto;
import com.example.scheduledevelop.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling session-based login and logout endpoints.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(
            @Valid @RequestBody LoginRequestDto request,
            HttpServletRequest httpServletRequest
    ) {
        LoginResponseDto response = userService.login(request);

        // Store authenticated user ID in HttpSession to issue JSESSIONID cookie.
        HttpSession session = httpServletRequest.getSession(true);
        session.setAttribute(SessionConst.LOGIN_USER_ID, response.getId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpServletRequest) {
        HttpSession session = httpServletRequest.getSession(false);
        if (session == null || session.getAttribute(SessionConst.LOGIN_USER_ID) == null) {
            throw new UnauthorizedException("로그인이 필요합니다.");
        }
        session.invalidate();
        return ResponseEntity.noContent().build();
    }
}
