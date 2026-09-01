package com.clouddrive.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JwtAuthenticationFilter — Validates the JWT token on every HTTP request.
 *
 * Extends OncePerRequestFilter, which guarantees this filter runs
 * exactly once per request (not once per filter chain invocation),
 * even in complex servlet dispatch scenarios (e.g., forwards, includes).
 *
 * -------------------------------------------------------------------
 * Filter Position in the Security Chain
 * -------------------------------------------------------------------
 * Registered BEFORE UsernamePasswordAuthenticationFilter in SecurityConfig:
 *
 *   Request → JwtAuthenticationFilter → UsernamePasswordAuthenticationFilter
 *                                       → ... → Controller
 *
 * This means the JWT check runs first. If the token is valid, the
 * authentication is set in SecurityContextHolder before any other
 * filter sees the request.
 *
 * -------------------------------------------------------------------
 * What This Filter Does (per request)
 * -------------------------------------------------------------------
 *   1. Read the Authorization header.
 *   2. If missing or not starting with "Bearer " → skip (pass through).
 *      Public endpoints (/api/auth/**) reach the controller this way.
 *   3. Extract the token (remove the "Bearer " prefix).
 *   4. Validate the token (signature + expiry) via JwtService.
 *   5. If invalid → skip. Spring Security returns 401 via the
 *      configured AuthenticationEntryPoint in SecurityConfig.
 *   6. If valid → extract email, load UserDetails, set authentication
 *      in SecurityContextHolder.
 *   7. Pass the request to the next filter in the chain.
 *
 * -------------------------------------------------------------------
 * SecurityContextHolder
 * -------------------------------------------------------------------
 * Setting authentication here tells Spring Security:
 *   "This request is authenticated. Allow it through to the controller."
 * Without this, Spring Security treats the request as anonymous and
 * blocks it (returns 401) for any protected endpoint.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService             jwtService;
    private final UserDetailsServiceImpl userDetailsService;

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest  request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain         filterChain
    ) throws ServletException, IOException {

        // Step 1: Read the Authorization header
        String authHeader = request.getHeader("Authorization");

        // Step 2: No token or wrong prefix → skip this filter
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Step 3: Extract the raw token (strip "Bearer " prefix)
        String token = authHeader.substring(BEARER_PREFIX.length());

        // Step 4: Validate — checks signature and expiry
        if (!jwtService.isTokenValid(token)) {
            log.debug("Invalid or expired JWT token for request: {}", request.getRequestURI());
            filterChain.doFilter(request, response);
            return;
        }

        // Step 5: Extract email from the verified token
        String email = jwtService.extractEmail(token);

        // Step 6: Only set authentication if not already set
        // (Avoids re-authenticating on the same request, e.g., after a forward)
        if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Load the user from the database to get their current details
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);

            // Build the authentication object — no credentials (token already verified)
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,                         // credentials not needed post-validation
                            userDetails.getAuthorities()  // empty list in MVP
                    );

            // Attach request metadata (IP address, session ID) — useful for audit logs
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            // Tell Spring Security this request is authenticated
            SecurityContextHolder.getContext().setAuthentication(authToken);

            log.debug("Authenticated user '{}' for request: {}", email, request.getRequestURI());
        }

        // Step 7: Continue to the next filter / controller
        filterChain.doFilter(request, response);
    }
}
