package com.itam.itam.auth.dto;

/** MFA setup payload consumed by authenticator apps. */
public record MfaSetupResponse(String secret, String qrCodeUrl, String otpauthUrl) {}
