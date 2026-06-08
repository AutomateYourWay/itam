package com.itam.itam.auth;

import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.http.MediaType;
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
    private static final String PERMISSION_PREFIX = "PERMISSION_";
    private static final String SIGN_IN_PATH = "/v1/auth/sign-in";
    private static final String SIGN_OUT_PATH = "/v1/auth/sign-out";
    private static final String REFRESH_PATH = "/v1/auth/refresh";
    private static final String TENANT_SIGNUP_PATH = "/v1/tenants/signup";
    private static final String AGENT_PATH_PREFIX = "/agents/";

    private final JwtService jwtService;
    private final TenantRepository tenantRepository;
    private final AuthCookieService authCookieService;

    public JwtAuthenticationFilter(
            final JwtService jwtService,
            final TenantRepository tenantRepository,
            final AuthCookieService authCookieService
    ) {
        this.jwtService = jwtService;
        this.tenantRepository = tenantRepository;
        this.authCookieService = authCookieService;
    }

    /**
     * Validates a bearer token or browser auth cookie when present.
     */
    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain
    ) throws ServletException, IOException {
        final Optional<String> token = resolveToken(request);
        if (token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            final AuthenticatedUser authenticatedUser = jwtService.parseAccessToken(token.get());
            final Tenant tenant = tenantRepository.findById(authenticatedUser.tenantId())
                    .orElseThrow(
                            () -> new AuthenticationFailedException("Token tenant no longer exists")
                    );
            TenantContext.setTenant(tenant);
            SecurityContextHolder.getContext()
                    .setAuthentication(toAuthentication(authenticatedUser));
            filterChain.doFilter(request, response);
        } catch (AuthenticationFailedException ex) {
            writeUnauthorized(response, ex.getMessage());
        } finally {
            SecurityContextHolder.clearContext();
            TenantContext.clear();
        }
    }

    /** Public routes must not fail because the browser still has a stale token. */
    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        final String servletPath = request.getServletPath();
        return SIGN_IN_PATH.equals(servletPath) || SIGN_OUT_PATH.equals(servletPath)
                || REFRESH_PATH.equals(servletPath) || TENANT_SIGNUP_PATH.equals(servletPath)
                || servletPath.startsWith(AGENT_PATH_PREFIX);
    }

    private Optional<String> resolveToken(final HttpServletRequest request) {
        final String authorization = request.getHeader(AUTHORIZATION_HEADER);
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            return Optional.of(authorization.substring(BEARER_PREFIX.length()));
        }
        return authCookieService.readAuthToken(request);
    }

    private Authentication toAuthentication(final AuthenticatedUser authenticatedUser) {
        final List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(ROLE_PREFIX + authenticatedUser.role().name()));
        authenticatedUser.role().permissions().stream().map(
                permission -> new SimpleGrantedAuthority(PERMISSION_PREFIX + permission.name())
        ).forEach(authorities::add);
        return new UsernamePasswordAuthenticationToken(authenticatedUser, null, authorities);
    }

    private void writeUnauthorized(final HttpServletResponse response, final String message)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"success":false,"message":"%s","data":null,"timestamp":"%s"}\
                """.formatted(message, Instant.now()));
    }
}
