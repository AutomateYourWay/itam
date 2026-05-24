package com.itam.itam.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Typed configuration for authentication, JWT signing, and browser access. */
@Validated
@ConfigurationProperties(prefix = "itam.security")
public record AuthProperties(
        @Valid @NotNull Jwt jwt, @Valid @NotNull Cors cors, @Valid @NotNull BrowserCookie cookie
) {

    /** JWT signing and validation settings. */
    public record Jwt(
            @NotBlank String secret, @NotBlank String issuer, @NotBlank String audience,
            @NotNull Duration accessTokenTtl
    ) {}

    /** Allowed browser origins for React clients. */
    public record Cors(@NotEmpty List<String> allowedOrigins) {

        public Cors {
            if (allowedOrigins != null && allowedOrigins.contains("*")) {
                throw new IllegalArgumentException(
                        "CORS allowed origins must list explicit origins when credentials are enabled"
                );
            }
        }
    }

    /** Browser cookie settings for httpOnly JWT persistence. */
    public record BrowserCookie(
            @NotBlank String name, @NotBlank String path, String domain, boolean secure,
            @NotBlank String sameSite, Duration maxAge
    ) {}
}
