package com.itam.itam.auth.dto;

import com.itam.itam.user.dto.UserResponse;
import java.time.Instant;

/** Authenticated session payload for browser clients. */
public record SignInResponse(
        String tokenType, String accessToken, Instant expiresAt, UserResponse user
) {}
