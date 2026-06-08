package com.itam.itam.auth;

import jakarta.servlet.http.HttpServletResponse;
import com.itam.itam.agent.AgentAuthenticationFilter;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** Central Spring Security configuration for the stateless REST API. */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfig {

    private static final List<String> ALLOWED_METHODS = List
            .of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
    private static final List<String> ALLOWED_HEADERS = List
            .of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, "X-Tenant-Id");
    private static final String VIEW_ASSETS = "PERMISSION_VIEW_ASSETS";
    private static final String VIEW_ASSIGNED_ASSETS = "PERMISSION_VIEW_ASSIGNED_ASSETS";
    private static final String EDIT_ASSETS = "PERMISSION_EDIT_ASSETS";
    private static final String DELETE_ASSETS = "PERMISSION_DELETE_ASSETS";
    private static final String MANAGE_USERS = "PERMISSION_MANAGE_USERS";
    private static final String MANAGE_POLICIES = "PERMISSION_MANAGE_POLICIES";
    private static final String VIEW_AGENTS = "PERMISSION_VIEW_AGENTS";
    private static final String MANAGE_AGENTS = "PERMISSION_MANAGE_AGENTS";
    private static final String RUN_AGENT_COMMANDS = "PERMISSION_RUN_AGENT_COMMANDS";
    private static final String VIEW_SOFTWARE_INVENTORY = "PERMISSION_VIEW_SOFTWARE_INVENTORY";
    private static final String MANAGE_LICENSES = "PERMISSION_MANAGE_LICENSES";
    private static final String MANAGE_VENDORS = "PERMISSION_MANAGE_VENDORS";
    private static final String MANAGE_TAGS = "PERMISSION_MANAGE_TAGS";
    private static final String MANAGE_LOCATIONS = "PERMISSION_MANAGE_LOCATIONS";
    private static final String MANAGE_RESERVATIONS = "PERMISSION_MANAGE_RESERVATIONS";
    private static final String MANAGE_TENANT = "PERMISSION_MANAGE_TENANT";
    private static final String VIEW_AUDIT_LOGS = "PERMISSION_VIEW_AUDIT_LOGS";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AgentAuthenticationFilter agentAuthenticationFilter;
    private final SignInRateLimitFilter signInRateLimitFilter;
    private final AuthProperties authProperties;

    public SecurityConfig(
            final JwtAuthenticationFilter jwtAuthenticationFilter,
            final AgentAuthenticationFilter agentAuthenticationFilter,
            final SignInRateLimitFilter signInRateLimitFilter,
            final AuthProperties authProperties
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.agentAuthenticationFilter = agentAuthenticationFilter;
        this.signInRateLimitFilter = signInRateLimitFilter;
        this.authProperties = authProperties;
    }

    /** Applies stateless JWT authentication and route authorization rules. */
    @Bean
    SecurityFilterChain securityFilterChain(final HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable).cors(Customizer.withDefaults())
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                ).exceptionHandling(
                        exceptions -> exceptions.authenticationEntryPoint(
                                (request, response, authException) -> writeError(
                                        response,
                                        HttpServletResponse.SC_UNAUTHORIZED,
                                        "Authentication required"
                                )
                        ).accessDeniedHandler(
                                (request, response, accessDeniedException) -> writeError(
                                        response,
                                        HttpServletResponse.SC_FORBIDDEN,
                                        "Access denied"
                                )
                        )
                )
                .authorizeHttpRequests(
                        auth -> auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                .requestMatchers(
                                        "/v1/auth/sign-in",
                                        "/v1/auth/refresh",
                                        "/v1/auth/sign-out",
                                        "/v1/tenants/signup",
                                        "/agents/enroll"
                                ).permitAll().requestMatchers(
                                        "/actuator/health",
                                        "/actuator/health/**",
                                        "/swagger-ui.html",
                                        "/swagger-ui/**",
                                        "/v3/api-docs/**"
                                ).permitAll().requestMatchers("/agents/**").hasRole("AGENT")
                                .requestMatchers(HttpMethod.GET, "/v1/audit-logs/**")
                                .hasAuthority(VIEW_AUDIT_LOGS)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/*/audit-logs")
                                .hasAuthority(VIEW_AUDIT_LOGS)
                                .requestMatchers(HttpMethod.GET, "/v1/dashboard")
                                .hasAnyAuthority(VIEW_ASSETS, VIEW_AGENTS, VIEW_AUDIT_LOGS)
                                .requestMatchers("/v1/mfa/**").authenticated()
                                .requestMatchers(HttpMethod.GET, "/v1/notifications/**")
                                .authenticated()
                                .requestMatchers(HttpMethod.POST, "/v1/notifications/read")
                                .authenticated().requestMatchers(HttpMethod.GET, "/v1/tags/**")
                                .hasAnyAuthority(VIEW_ASSETS, EDIT_ASSETS, MANAGE_VENDORS)
                                .requestMatchers("/v1/tags/**").hasAuthority(MANAGE_TAGS)
                                .requestMatchers(HttpMethod.GET, "/v1/reports/warranties")
                                .hasAuthority(VIEW_ASSETS)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/*/agent")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/*/agent/inventory/**")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/*/agent/software")
                                .hasAnyAuthority(
                                        VIEW_AGENTS,
                                        MANAGE_AGENTS,
                                        VIEW_SOFTWARE_INVENTORY
                                ).requestMatchers(HttpMethod.GET, "/v1/assets/*/agent/commands")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS, RUN_AGENT_COMMANDS)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/*/agent/policy")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS, MANAGE_POLICIES)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/*/reservations/**")
                                .hasAnyAuthority(VIEW_ASSETS, EDIT_ASSETS, MANAGE_RESERVATIONS)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/*/availability")
                                .hasAnyAuthority(VIEW_ASSETS, EDIT_ASSETS, MANAGE_RESERVATIONS)
                                .requestMatchers(HttpMethod.GET, "/v1/reservations/**")
                                .hasAnyAuthority(VIEW_ASSETS, EDIT_ASSETS, MANAGE_RESERVATIONS)
                                .requestMatchers(HttpMethod.GET, "/v1/assets/**")
                                .hasAnyAuthority(VIEW_ASSETS, VIEW_ASSIGNED_ASSETS)
                                .requestMatchers(HttpMethod.DELETE, "/v1/assets/*/tags/*")
                                .hasAuthority(EDIT_ASSETS)
                                .requestMatchers(HttpMethod.DELETE, "/v1/assets/**")
                                .hasAuthority(DELETE_ASSETS)
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/v1/assets/*/checkout",
                                        "/v1/assets/*/checkin"
                                ).hasAuthority(EDIT_ASSETS)
                                .requestMatchers(HttpMethod.POST, "/v1/assets/*/tags")
                                .hasAuthority(EDIT_ASSETS)
                                .requestMatchers(HttpMethod.POST, "/v1/assets/*/reservations")
                                .hasAnyAuthority(EDIT_ASSETS, MANAGE_RESERVATIONS)
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/v1/assets/*/reservations/*/cancel"
                                ).hasAnyAuthority(EDIT_ASSETS, MANAGE_RESERVATIONS)
                                .requestMatchers(HttpMethod.POST, "/v1/assets/*/agent/commands")
                                .hasAuthority(RUN_AGENT_COMMANDS)
                                .requestMatchers(HttpMethod.PUT, "/v1/assets/*/agent/policy")
                                .hasAuthority(MANAGE_POLICIES)
                                .requestMatchers(HttpMethod.POST, "/v1/assets/**")
                                .hasAuthority(EDIT_ASSETS)
                                .requestMatchers(HttpMethod.PUT, "/v1/assets/**")
                                .hasAuthority(EDIT_ASSETS)
                                .requestMatchers(HttpMethod.GET, "/v1/agent-enrollment-tokens/**")
                                .hasAuthority(MANAGE_AGENTS)
                                .requestMatchers(HttpMethod.POST, "/v1/agent-enrollment-tokens/**")
                                .hasAuthority(MANAGE_AGENTS)
                                .requestMatchers(HttpMethod.GET, "/v1/agent-devices/**")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS)
                                .requestMatchers(HttpMethod.GET, "/v1/agents/offline")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS)
                                .requestMatchers(HttpMethod.GET, "/v1/patch-status")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS)
                                .requestMatchers(HttpMethod.POST, "/v1/agent-devices/*/commands")
                                .hasAuthority(RUN_AGENT_COMMANDS)
                                .requestMatchers(HttpMethod.PUT, "/v1/agent-devices/*/policy")
                                .hasAuthority(MANAGE_POLICIES)
                                .requestMatchers(HttpMethod.GET, "/v1/agent-policy/**")
                                .hasAnyAuthority(VIEW_AGENTS, MANAGE_AGENTS, MANAGE_POLICIES)
                                .requestMatchers(HttpMethod.PUT, "/v1/agent-policy/**")
                                .hasAuthority(MANAGE_POLICIES)
                                .requestMatchers(HttpMethod.GET, "/v1/software/**")
                                .hasAnyAuthority(VIEW_SOFTWARE_INVENTORY, MANAGE_LICENSES)
                                .requestMatchers(HttpMethod.GET, "/v1/software-licenses/**")
                                .hasAnyAuthority(VIEW_SOFTWARE_INVENTORY, MANAGE_LICENSES)
                                .requestMatchers("/v1/software-licenses/**")
                                .hasAuthority(MANAGE_LICENSES)
                                .requestMatchers(HttpMethod.GET, "/v1/vendors/**")
                                .hasAnyAuthority(VIEW_ASSETS, MANAGE_VENDORS)
                                .requestMatchers("/v1/vendors/**").hasAuthority(MANAGE_VENDORS)
                                .requestMatchers(HttpMethod.GET, "/v1/locations/**")
                                .hasAnyAuthority(VIEW_ASSETS, MANAGE_LOCATIONS)
                                .requestMatchers("/v1/locations/**").hasAuthority(MANAGE_LOCATIONS)
                                .requestMatchers(HttpMethod.GET, "/v1/users/**")
                                .hasAnyAuthority(MANAGE_USERS, EDIT_ASSETS, MANAGE_RESERVATIONS)
                                .requestMatchers("/v1/users/**").hasAuthority(MANAGE_USERS)
                                .requestMatchers("/v1/tenants/**").hasAuthority(MANAGE_TENANT)
                                .requestMatchers(HttpMethod.GET, "/v1/csv/**")
                                .hasAuthority(VIEW_ASSETS).requestMatchers("/v1/csv/**")
                                .hasAuthority(EDIT_ASSETS).anyRequest().authenticated()
                ).addFilterBefore(signInRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(
                        agentAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                ).build();
    }

    /** Restricts browser access to configured React application origins. */
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        final CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(
                authProperties.cors().allowedOrigins().stream()
                        .filter(origin -> !origin.contains("*")).toList()
        );
        configuration.setAllowedOriginPatterns(
                authProperties.cors().allowedOrigins().stream()
                        .filter(origin -> origin.contains("*")).toList()
        );
        configuration.setAllowedMethods(ALLOWED_METHODS);
        configuration.setAllowedHeaders(ALLOWED_HEADERS);
        configuration.setExposedHeaders(List.of(HttpHeaders.AUTHORIZATION));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * Disables Spring Boot's generated development user; application auth is
     * JWT-only.
     */
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(
                    "Password authentication is handled by AuthService"
            );
        };
    }

    private void writeError(
            final HttpServletResponse response,
            final int status,
            final String message
    ) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"success":false,"message":"%s","data":null,"timestamp":"%s"}\
                """.formatted(message, Instant.now()));
    }
}
