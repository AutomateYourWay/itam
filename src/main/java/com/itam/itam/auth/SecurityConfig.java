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
                )
                .exceptionHandling(
                        exceptions -> exceptions
                                .authenticationEntryPoint(
                                        (request, response, authException) -> writeError(
                                                response,
                                                HttpServletResponse.SC_UNAUTHORIZED,
                                                "Authentication required"
                                        )
                                )
                                .accessDeniedHandler(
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
                                        "/v1/auth/sign-out",
                                        "/v1/tenants/signup",
                                        "/agents/enroll"
                                ).permitAll()
                                .requestMatchers(
                                        "/swagger-ui.html",
                                        "/swagger-ui/**",
                                        "/v3/api-docs/**"
                                ).permitAll().requestMatchers("/agents/**").hasRole("AGENT")
                                .requestMatchers("/v1/agent-enrollment-tokens/**").hasRole("ADMIN")
                                .requestMatchers("/v1/agent-policy/**")
                                .hasAnyRole("ADMIN", "MANAGER")
                                .requestMatchers("/v1/agent-devices/**")
                                .hasAnyRole("ADMIN", "MANAGER")
                                .requestMatchers("/v1/software/**", "/v1/software-licenses/**")
                                .hasAnyRole("ADMIN", "MANAGER").requestMatchers("/v1/tenants/**")
                                .hasRole("ADMIN").requestMatchers("/v1/users/**")
                                .hasAnyRole("ADMIN", "MANAGER").anyRequest().authenticated()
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
        configuration.setAllowedOrigins(authProperties.cors().allowedOrigins());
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
