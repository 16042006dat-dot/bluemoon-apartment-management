package com.bluemoon.backend.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Giới hạn tần suất gọi các API xác thực theo IP (chống Brute-Force mật khẩu & Spam OTP).
 * - POST /api/auth/login: tối đa 15 lần / phút / IP
 * - POST /api/auth/register*, /api/auth/forgot-password/*: tối đa 8 lần / phút / IP
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int LOGIN_LIMIT = 15;
    private static final int AUTH_SENSITIVE_LIMIT = 8;
    private static final int MAX_TRACKED_KEYS = 5_000;

    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    @Value("${bluemoon.security.rate-limit.enabled:true}")
    private boolean enabled;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!enabled || !"POST".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        int limit = resolveLimit(path);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = resolveClientIp(request) + "|" + (path.equals("/api/auth/login") ? "login" : "auth");
        if (!tryConsume(clientKey, limit)) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(String.format(
                    "{\"timestamp\":\"%s\",\"status\":429,\"error\":\"Too Many Requests\","
                            + "\"message\":\"Bạn thao tác quá nhanh, vui lòng thử lại sau 1 phút\",\"path\":\"%s\"}",
                    LocalDateTime.now(), path.replace("\\", "\\\\").replace("\"", "\\\"")));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static int resolveLimit(String path) {
        if ("/api/auth/login".equals(path)) {
            return LOGIN_LIMIT;
        }
        if (path.startsWith("/api/auth/register") || path.startsWith("/api/auth/forgot-password")) {
            return AUTH_SENSITIVE_LIMIT;
        }
        return 0;
    }

    private boolean tryConsume(String key, int limit) {
        long now = System.currentTimeMillis();
        if (buckets.size() > MAX_TRACKED_KEYS) {
            buckets.clear();
        }
        Deque<Long> timestamps = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() >= WINDOW_MS) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
