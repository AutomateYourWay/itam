package com.itam.itam.tenant;

import com.itam.itam.tenant.dto.TenantRequest;
import com.itam.itam.tenant.dto.TenantResponse;
import com.itam.itam.tenant.dto.TenantSignupRequest;
import com.itam.itam.tenant.dto.TenantSignupResponse;
import java.util.List;
import java.util.UUID;

/** Service contract for tenant/company profile use cases. */
public interface TenantService {

    /** Lists all tenants. */
    List<TenantResponse> list();

    /** Returns a tenant by UUID. */
    TenantResponse get(UUID id);

    /** Creates a tenant after enforcing subdomain uniqueness. */
    TenantResponse create(TenantRequest request);

    /** Signs up a tenant and creates the first admin user. */
    TenantSignupResponse signup(TenantSignupRequest request);

    /** Updates an existing tenant after enforcing subdomain uniqueness. */
    TenantResponse update(UUID id, TenantRequest request);

    /** Deletes a tenant by UUID. */
    void delete(UUID id);
}
