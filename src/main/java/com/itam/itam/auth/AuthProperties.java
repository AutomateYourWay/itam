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
public record AuthProperties(@Valid @NotNull Jwt jwt, @Valid @NotNull Cors cors) {

    /** JWT signing and validation settings. */
    public record Jwt(
            @NotBlank String secret, @NotBlank String issuer, @NotBlank String audience,
            @NotNull Duration accessTokenTtl
    ) {}

    /** Allowed browser origins for React clients. */
    public record Cors(@NotEmpty List<String> allowedOrigins) {}
}
