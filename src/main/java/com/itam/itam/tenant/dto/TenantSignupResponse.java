package com.itam.itam.tenant.dto;

import com.itam.itam.user.dto.UserResponse;

/**
 * Response returned after a tenant signup creates the tenant and first admin
 * user.
 */
public record TenantSignupResponse(TenantResponse tenant, UserResponse user) {}
