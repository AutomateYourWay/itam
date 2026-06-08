package com.itam.itam.auth;

import com.itam.itam.auth.dto.SignInResponse;

/** Browser session payload plus the httpOnly refresh token set as a cookie. */
public record AuthSession(SignInResponse response, String refreshToken) {}
