package com.itam.itam.auth;

import com.itam.itam.user.UserRole;
import java.util.UUID;

/** Authenticated account identity extracted from a validated JWT. */
public record AuthenticatedUser(UUID userId, UUID tenantId, String email, UserRole role) {}
