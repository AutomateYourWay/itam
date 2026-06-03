package com.itam.itam.agent;

import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Authenticates `/agents/**` requests with an agent bearer token. */
@Component
public class AgentAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ENROLL_PATH = "/agents/enroll";

    private final AgentTokenRepository agentTokenRepository;
    private final AgentDeviceRepository agentDeviceRepository;
    private final TenantRepository tenantRepository;
    private final AgentTokenService tokenService;
    private final Clock clock;

    public AgentAuthenticationFilter(
            final AgentTokenRepository agentTokenRepository,
            final AgentDeviceRepository agentDeviceRepository,
            final TenantRepository tenantRepository,
            final AgentTokenService tokenService,
            final Clock clock
    ) {
        this.agentTokenRepository = agentTokenRepository;
        this.agentDeviceRepository = agentDeviceRepository;
        this.tenantRepository = tenantRepository;
        this.tokenService = tokenService;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        final String path = request.getServletPath();
        return !path.startsWith("/agents/") || ENROLL_PATH.equals(path);
    }

    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain
    ) throws ServletException, IOException {
        final Optional<String> tokenValue = resolveToken(request);
        if (tokenValue.isEmpty()) {
            writeUnauthorized(response, "Agent bearer token is required");
            return;
        }
        final UUID pathDeviceId = resolveDeviceId(request);
        if (pathDeviceId == null) {
            writeUnauthorized(response, "Agent device id is invalid");
            return;
        }

        final Optional<AgentToken> token = agentTokenRepository
                .findByTokenHash(tokenService.hash(tokenValue.get()));
        if (token.isEmpty() || !token.get().isActiveFor(pathDeviceId)) {
            writeUnauthorized(response, "Invalid agent token");
            return;
        }

        final Tenant tenant = tenantRepository.findById(token.get().getTenantId()).orElse(null);
        if (tenant == null) {
            writeUnauthorized(response, "Token tenant no longer exists");
            return;
        }

        try {
            TenantContext.setTenant(tenant);
            final AgentDevice device = agentDeviceRepository.findById(pathDeviceId).orElse(null);
            if (device == null || !device.getTenantId().equals(token.get().getTenantId())) {
                writeUnauthorized(response, "Invalid agent token");
                return;
            }

            token.get().markUsed(Instant.now(clock));
            agentTokenRepository.save(token.get());
            final AgentPrincipal principal = new AgentPrincipal(
                    device.getTenantId(),
                    device.getId(),
                    token.get().getId()
            );
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_AGENT"))
                    )
            );
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
            TenantContext.clear();
        }
    }

    private Optional<String> resolveToken(final HttpServletRequest request) {
        final String authorization = request.getHeader(AUTHORIZATION_HEADER);
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            return Optional.of(authorization.substring(BEARER_PREFIX.length()));
        }
        return Optional.empty();
    }

    private UUID resolveDeviceId(final HttpServletRequest request) {
        final String[] parts = request.getServletPath().split("/");
        if (parts.length < 3) {
            return null;
        }
        try {
            return UUID.fromString(parts[2]);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void writeUnauthorized(final HttpServletResponse response, final String message)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"error":{"code":"invalid_agent_token","message":"%s"}}\
                """.formatted(message));
    }
}
