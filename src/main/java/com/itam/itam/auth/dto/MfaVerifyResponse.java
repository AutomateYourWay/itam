package com.itam.itam.auth.dto;

import java.util.List;

/** Recovery codes returned after MFA enablement. */
public record MfaVerifyResponse(boolean mfaEnabled, List<String> recoveryCodes) {}
