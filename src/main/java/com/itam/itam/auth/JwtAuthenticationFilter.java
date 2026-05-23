package com.itam.itam.auth;

import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates bearer JWTs and makes the token tenant active for the request.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ROLE_PREFIX = "ROLE_";
    private static final String SIGN_IN_PATH = "/v1/auth/sign-in";
    private static final String TENANT_SIGNUP_PATH = "/v1/tenants/signup";

    private final JwtService jwtService;
    private final TenantRepository tenantRepository;

    public JwtAuthenticationFilter(
            final JwtService jwtService,
            final TenantRepository tenantRepository
    ) {
        this.jwtService = jwtService;
        this.tenantRepository = tenantRepository;
    }

    /**
     * Validates a bearer token when present and leaves public requests anonymous.
     */
    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain
    ) throws ServletException, IOException {
        final String authorization = request.getHeader(AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            final String token = authorization.substring(BEARER_PREFIX.length());
            final AuthenticatedUser authenticatedUser = jwtService.parseAccessToken(token);
            final Tenant tenant = tenantRepository.findById(authenticatedUser.tenantId())
                    .orElseThrow(
                            () -> new AuthenticationFailedException("Token tenant no longer exists")
                    );
            TenantContext.setTenant(tenant);
            SecurityContextHolder.getContext()
                    .setAuthentication(toAuthentication(authenticatedUser));
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
            TenantContext.clear();
        }
    }

    /** Public routes must not fail because the browser still has a stale token. */
    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        final String servletPath = request.getServletPath();
        return SIGN_IN_PATH.equals(servletPath) || TENANT_SIGNUP_PATH.equals(servletPath);
    }

    private Authentication toAuthentication(final AuthenticatedUser authenticatedUser) {
        final SimpleGrantedAuthority authority = new SimpleGrantedAuthority(
                ROLE_PREFIX + authenticatedUser.role().name()
        );
        return new UsernamePasswordAuthenticationToken(authenticatedUser, null, List.of(authority));
    }
}
