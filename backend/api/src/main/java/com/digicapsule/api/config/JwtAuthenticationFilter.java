package com.digicapsule.api.config;

import com.digicapsule.api.services.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        // Removed: if (request.getServletPath().startsWith("/api/v1/auth")) ...
        // We MUST process /auth/session to populate the SecurityContext.
        // /auth/login and /auth/register are permitAll() in SecurityConfig, so
        // populating context (or failing to) won't block them.

        String jwt = null;

        if (request.getCookies() != null) {
            for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
                if ("dc_access".equals(cookie.getName())) {
                    jwt = cookie.getValue();
                    break;
                }
            }
        }

        if (jwt == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            final String userEmail = jwtService.extractUsername(jwt);

            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                var userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                // Validate against userDetails if possible, or just trust signature from
                // extractUsername
                // Ideally: if (jwtService.isTokenValid(jwt, userDetails)) { ... }
                // For now, assume extractUsername success + user lookup success is enough for
                // MVP, or:
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            // Log error
            System.err.println("JWT Authentication Failed: " + e.getMessage());
            // We can either:
            // 1. Clear context and proceed (let SecurityConfig trigger EntryPoint on
            // .authenticated() check)
            // 2. Return error immediately.
            SecurityContextHolder.clearContext();
            // Let it proceed. If endpoint allows public, they get in. If not, EntryPoint
            // handles it.
        }

        filterChain.doFilter(request, response);
    }
}
