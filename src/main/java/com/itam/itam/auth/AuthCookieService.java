package com.itam.itam.auth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

/** Creates and reads the httpOnly auth cookie used by browser clients. */
@Service
public class AuthCookieService {

    private final AuthProperties authProperties;

    public AuthCookieService(final AuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    /** Adds the signed access token as a browser-only session cookie. */
    public void addAuthCookie(final HttpServletResponse response, final String token) {
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                cookieBuilder(cookieName(), token, maxAge()).build().toString()
        );
    }

    /** Adds the longer-lived refresh token used to renew browser sessions. */
    public void addRefreshCookie(final HttpServletResponse response, final String token) {
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                cookieBuilder(refreshCookieName(), token, maxAge()).build().toString()
        );
    }

    /** Clears the browser auth cookie using the same matching settings. */
    public void clearAuthCookie(final HttpServletResponse response) {
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                cookieBuilder(cookieName(), "", Duration.ZERO).build().toString()
        );
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                cookieBuilder(refreshCookieName(), "", Duration.ZERO).build().toString()
        );
    }

    /** Reads the auth token from the browser cookie when one is present. */
    public Optional<String> readAuthToken(final HttpServletRequest request) {
        final Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies).filter(cookie -> cookieName().equals(cookie.getName()))
                .map(Cookie::getValue).filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    /** Reads the refresh token from the browser cookie when one is present. */
    public Optional<String> readRefreshToken(final HttpServletRequest request) {
        final Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies).filter(cookie -> refreshCookieName().equals(cookie.getName()))
                .map(Cookie::getValue).filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    private ResponseCookie.ResponseCookieBuilder cookieBuilder(
            final String name,
            final String value,
            final Duration maxAge
    ) {
        final AuthProperties.BrowserCookie cookie = authProperties.cookie();
        final ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(name, value)
                .httpOnly(true).secure(cookie.secure()).sameSite(cookie.sameSite())
                .path(cookie.path()).maxAge(maxAge);
        if (cookie.domain() != null && !cookie.domain().isBlank()) {
            builder.domain(cookie.domain());
        }
        return builder;
    }

    private String cookieName() {
        return authProperties.cookie().name();
    }

    private String refreshCookieName() {
        return cookieName() + "_REFRESH";
    }

    private Duration maxAge() {
        final Duration configuredMaxAge = authProperties.cookie().maxAge();
        return configuredMaxAge == null ? authProperties.jwt().accessTokenTtl() : configuredMaxAge;
    }
}
