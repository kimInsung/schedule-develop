package com.example.scheduledevelop.common.auth;

import com.example.scheduledevelop.common.exception.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Servlet filter enforcing HttpSession login checks on protected API endpoints.
 * Whitelists signup, login, and public GET read APIs while inspecting both HTTP method and URI.
 */
@Component
@RequiredArgsConstructor
public class LoginCheckFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api/";
    private static final String SIGNUP_URI = "/api/users/signup";
    private static final String LOGIN_URI = "/api/login";
    private static final Set<String> PUBLIC_GET_PATHS = Set.of(
            "/api/users",
            "/api/schedules",
            "/api/schedules/page"
    );
    // Use exact paths and numeric ID (\d+) patterns instead of broad prefixes so future non-ID
    // or nested GET subpaths (e.g. /api/users/me, /api/users/1/settings) are not inadvertently whitelisted.
    private static final List<Pattern> PUBLIC_GET_PATTERNS = List.of(
            Pattern.compile("^/api/users/\\d+$"),
            Pattern.compile("^/api/schedules/\\d+$"),
            Pattern.compile("^/api/schedules/\\d+/comments$"),
            Pattern.compile("^/api/comments/\\d+$")
    );

    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = extractPath(request);
        String method = request.getMethod();

        // Allow non-API paths (e.g. /error) and explicitly whitelisted public endpoints.
        if (!path.startsWith(API_PREFIX) || isWhitelisted(method, path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Check existing session only; never create an empty session for unauthenticated requests.
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SessionConst.LOGIN_USER_ID) == null) {
            writeUnauthorizedResponse(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String extractPath(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && requestUri.startsWith(contextPath)) {
            return requestUri.substring(contextPath.length());
        }
        return requestUri;
    }

    /**
     * Evaluates both HTTP method and URI so write endpoints (POST/PATCH/DELETE) remain protected
     * even under resource paths whose GET read endpoints are publicly accessible.
     */
    private boolean isWhitelisted(String method, String path) {
        if (HttpMethod.POST.matches(method)) {
            return SIGNUP_URI.equals(path) || LOGIN_URI.equals(path);
        }
        if (HttpMethod.GET.matches(method)) {
            return isPublicReadPath(path);
        }
        return false;
    }

    private boolean isPublicReadPath(String path) {
        return PUBLIC_GET_PATHS.contains(path)
                || PUBLIC_GET_PATTERNS.stream().anyMatch(pattern -> pattern.matcher(path).matches());
    }

    private void writeUnauthorizedResponse(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        ErrorResponse errorResponse = ErrorResponse.of(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
}
