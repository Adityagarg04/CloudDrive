package com.clouddrive.config;

import com.clouddrive.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * SecurityConfig — Full JWT-based security configuration for Phase 4+.
 *
 * Replaces the Phase 2 "permit all" skeleton.
 *
 * -------------------------------------------------------------------
 * Spring Security 6 Style
 * -------------------------------------------------------------------
 * Spring Security 6 (used with Spring Boot 3) removed the deprecated
 * WebSecurityConfigurerAdapter. The modern style uses:
 *   - @Bean SecurityFilterChain (defines HTTP security rules)
 *   - @Bean PasswordEncoder     (BCrypt for password hashing)
 *   - @Bean AuthenticationManager (required by Spring Security internals)
 *
 * -------------------------------------------------------------------
 * Key Security Decisions
 * -------------------------------------------------------------------
 * CSRF DISABLED:
 *   CSRF attacks exploit the browser's automatic cookie sending.
 *   Since CloudDrive uses JWT in the Authorization header (not cookies),
 *   CSRF is not applicable. Disabling it avoids false positives.
 *
 * STATELESS SESSIONS:
 *   Spring Security is told never to create an HttpSession.
 *   Every request must carry its own JWT — no server-side session state.
 *   This is required for horizontal scaling and REST API best practices.
 *
 * JWT FILTER POSITION:
 *   JwtAuthenticationFilter runs BEFORE UsernamePasswordAuthenticationFilter.
 *   By the time UPAF checks for credentials, the JWT filter has already
 *   set authentication in SecurityContextHolder (if the token was valid).
 *
 * -------------------------------------------------------------------
 * Public vs Protected Endpoints
 * -------------------------------------------------------------------
 * Public (no JWT required):
 *   POST /api/auth/register  → anyone can create an account
 *   POST /api/auth/login     → anyone can log in
 *   GET  /actuator/health    → health checks (load balancers, Docker)
 *   /v3/api-docs/**          → Swagger API spec (dev/staging)
 *   /swagger-ui/**           → Swagger UI (dev/staging)
 *   /swagger-ui.html         → Swagger UI redirect
 *
 * Protected (valid JWT required):
 *   Everything else — files, folders, shared links, user profile, etc.
 *
 * -------------------------------------------------------------------
 * CORS Configuration
 * -------------------------------------------------------------------
 * Allows the React frontend (Vite dev server on port 5173) and a
 * potential local port 3000 to make cross-origin requests.
 * In production, replace localhost origins with the actual domain.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    // -------------------------------------------------------------------
    // Core filter chain
    // -------------------------------------------------------------------

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // Disable CSRF — not needed for stateless JWT REST APIs
                .csrf(AbstractHttpConfigurer::disable)

                // Apply CORS configuration (allows React dev server)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Never create or use HttpSession — every request is self-contained
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Define public vs protected endpoints
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/**",
                                "/actuator/health",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        .anyRequest().authenticated()
                )

                // Custom 401 response for missing or invalid JWT
                // Triggered when an unauthenticated request reaches a protected endpoint
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write(
                                    "{\"status\":401," +
                                    "\"error\":\"Unauthorized\"," +
                                    "\"message\":\"Authentication required. " +
                                    "Please provide a valid JWT token in the Authorization header.\"}");
                        })
                )

                // Run JWT filter before Spring Security's default username/password filter
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

                .build();
    }

    // -------------------------------------------------------------------
    // Password encoding
    // -------------------------------------------------------------------

    /**
     * BCryptPasswordEncoder — used to hash passwords at registration
     * and verify them at login.
     *
     * BCrypt is adaptive: the work factor can be increased over time
     * as hardware gets faster, without changing existing hashed passwords.
     * Default work factor = 10 (2^10 = 1024 rounds). Acceptable for production.
     *
     * Declared as a @Bean so Spring can inject it into AuthService.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // -------------------------------------------------------------------
    // Authentication manager
    // -------------------------------------------------------------------

    /**
     * AuthenticationManager — used internally by Spring Security.
     *
     * Exposed as a @Bean so it can be injected into AuthService if needed.
     * AuthenticationConfiguration auto-configures it using the
     * UserDetailsService and PasswordEncoder beans defined above.
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    // -------------------------------------------------------------------
    // CORS
    // -------------------------------------------------------------------

    /**
     * CORS configuration — allows the React frontend to call the backend.
     *
     * In development: Vite runs on http://localhost:5173
     * In production:  Replace with the actual deployed frontend domain.
     *
     * allowCredentials(true) is required if the frontend sends cookies
     * alongside the JWT (not used in the MVP, but harmless to enable).
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Allowed origins (dev: Vite + fallback CRA port)
        config.setAllowedOrigins(List.of(
                "http://localhost:5173",
                "http://localhost:3000"
        ));

        // Standard REST methods
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));

        // Allow all headers (including Authorization for JWT)
        config.setAllowedHeaders(List.of("*"));

        // Allow credentials (cookies + Authorization header)
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
