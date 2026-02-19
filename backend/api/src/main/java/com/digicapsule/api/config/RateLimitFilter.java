package com.digicapsule.api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final StringRedisTemplate redisTemplate;

    // 20 requests per 10 minutes
    private static final int MAX_REQUESTS = 20;
    private static final int WINDOW_SECONDS = 600;

    @org.springframework.beans.factory.annotation.Value("${app.rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Override
    protected void doFilterInternal(@org.springframework.lang.NonNull HttpServletRequest request,
            @org.springframework.lang.NonNull HttpServletResponse response,
            @org.springframework.lang.NonNull FilterChain filterChain)
            throws ServletException, IOException {

        if (!rateLimitEnabled) {
            filterChain.doFilter(request, response);
            return;
        }

        // Rate limit public unlock endpoints (includes download)
        boolean isUnlockEndpoint = request.getRequestURI().startsWith("/api/v1/unlock");

        if (isUnlockEndpoint && request.getMethod().equalsIgnoreCase("GET")) {
            // Hygiene: check token length
            String token = request.getParameter("token");
            if (token == null || token.isBlank()) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing token");
                return;
            }
            if (token.length() > 200) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Token too long");
                return;
            }

            String ip = request.getRemoteAddr();
            // TODO: In prod behind proxy use X-Forwarded-For

            // Shared bucket for all public access from an IP
            String key = "rate_limit:public:" + ip;
            ValueOperations<String, String> ops = redisTemplate.opsForValue();

            Long count = ops.increment(key);
            if (count != null && count == 1) {
                redisTemplate.expire(key, Duration.ofSeconds(WINDOW_SECONDS));
            }

            if (count != null && count > MAX_REQUESTS) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.getWriter().write("Too many requests");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
