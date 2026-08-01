package com.clouddrive.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * ============================================================
 * PHASE 2 — Temporary Security Configuration
 * ============================================================
 *
 * PURPOSE:
 *   This class exists only to disable Spring Security's default
 *   "lock everything" behaviour during Phase 2 project verification.
 *
 *   Without this, Spring Security auto-configures HTTP Basic Auth
 *   on ALL endpoints (including Swagger UI), which would block our
 *   Phase 2 verification checks.
 *
 * WHAT IT DOES NOW:
 *   - Disables CSRF protection (correct for stateless REST APIs)
 *   - Permits ALL HTTP requests without any authentication
 *
 * WHAT REPLACES THIS IN PHASE 4:
 *   This entire file will be rewritten with the full JWT-based
 *   security configuration, including:
 *     - JwtAuthenticationFilter registered in the filter chain
 *     - Public endpoints whitelist (/api/auth/**, /api/share/**)
 *     - All other endpoints requiring a valid JWT token
 *     - CORS configuration for the React frontend
 *     - Session management set to STATELESS
 *
 * ⚠️  DO NOT use this configuration in production.
 * ============================================================
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Defines the HTTP security filter chain.
     *
     * SecurityFilterChain is the modern replacement for the deprecated
     * WebSecurityConfigurerAdapter (removed in Spring Security 6).
     *
     * Every incoming request passes through this chain.
     * In Phase 4, we will add our JwtAuthenticationFilter here.
     *
     * @param http the HttpSecurity builder provided by Spring
     * @return the configured SecurityFilterChain bean
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF: correct for stateless REST APIs that use JWT.
            // CSRF protection is designed for browser sessions with cookies.
            // Since we use JWT in Authorization headers, CSRF is not needed.
            .csrf(AbstractHttpConfigurer::disable)

            // Phase 2: permit all requests — no authentication required.
            // Phase 4: this block is replaced with JWT-protected routes.
            .authorizeHttpRequests(auth -> auth
                .anyRequest().permitAll()
            );

        return http.build();
    }
}
