package com.itam.itam.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Applies a small in-memory throttle to credential authentication attempts. */
@Component
public class SignInRateLimitFilter extends OncePerRequestFilter {

    private static final String SIGN_IN_PATH = "/v1/auth/sign-in";
    private static final int MAX_ATTEMPTS = 10;
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final Clock clock;
    private final Map<String, Deque<Instant>> attemptsByClient = new ConcurrentHashMap<>();

    public SignInRateLimitFilter(final Clock clock) {
        this.clock = clock;
    }

    /** Rejects excessive sign-in attempts before credential work is performed. */
    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain
    ) throws ServletException, IOException {
        final boolean isSignIn = SIGN_IN_PATH.equals(request.getServletPath());
        if (!isSignIn || isAllowed(clientKey(request))) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(429);
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(WINDOW.toSeconds()));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                """
                        {"success":false,"message":"Too many sign-in attempts","data":null,"timestamp":"%s"}\
                        """
                        .formatted(clock.instant())
        );
    }

    private boolean isAllowed(final String clientKey) {
        final Instant now = clock.instant();
        final Instant cutoff = now.minus(WINDOW);
        final Deque<Instant> attempts = attemptsByClient
                .computeIfAbsent(clientKey, key -> new ArrayDeque<>());
        synchronized (attempts) {
            while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
                attempts.removeFirst();
            }
            if (attempts.size() >= MAX_ATTEMPTS) {
                return false;
            }
            attempts.addLast(now);
            return true;
        }
    }

    private String clientKey(final HttpServletRequest request) {
        final String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
