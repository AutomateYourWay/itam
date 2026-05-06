package com.itam.itam.common.tenant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Reads the tenant header and stores it in {@link TenantContext} for the request lifetime. */
@Component
public class TenantContextFilter extends OncePerRequestFilter {

  public static final String TENANT_HEADER = "X-Tenant-Id";

  /** Captures and validates the tenant header before controller logic runs. */
  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String tenantHeader = request.getHeader(TENANT_HEADER);

    try {
      if (tenantHeader != null && !tenantHeader.isBlank()) {
        TenantContext.setTenantId(UUID.fromString(tenantHeader));
      }
      filterChain.doFilter(request, response);
    } catch (IllegalArgumentException ex) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST, "X-Tenant-Id must be a valid UUID");
    } finally {
      TenantContext.clear();
    }
  }
}
