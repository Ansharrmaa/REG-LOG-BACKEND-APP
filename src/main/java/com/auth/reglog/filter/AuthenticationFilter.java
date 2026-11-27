package com.auth.reglog.filter;

import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.Token;
import com.auth.reglog.entity.User;
import com.auth.reglog.repository.TokenRepository;
import com.auth.reglog.security.JwtTokenProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Filter that executes once per request:
 * 1. Sets CORS headers and handles pre-flight OPTIONS requests.
 * 2. Allows /api/users/register and /api/auth/login through without a token.
 * 3. For all other requests, reads the authToken cookie, verifies the JWT signature,
 *    checks expiration, and validates presence in the tokens table.
 * 4. Rejects non-admin users for /admin/** endpoints with 403 JSON.
 * 5. Attaches the authenticated user to the request.
 */
@Component
public class AuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRepository tokenRepository;

    @Value("${app.cors.allowed-origin:http://localhost:5173,http://localhost:5174}")
    private String allowedOrigins;

    public AuthenticationFilter(JwtTokenProvider jwtTokenProvider, TokenRepository tokenRepository) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenRepository = tokenRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // 1. Set CORS headers
        String origin = request.getHeader("Origin");
        if (origin != null && isAllowedOrigin(origin)) {
            response.setHeader("Access-Control-Allow-Origin", origin);
            response.setHeader("Access-Control-Allow-Credentials", "true");
            response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS, PATCH");
            response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With, Accept, Origin, X-XSRF-TOKEN");
            response.setHeader("Access-Control-Max-Age", "3600");
        }

        // Handle CORS pre-flight OPTIONS
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        String path = request.getRequestURI();
        org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).info("===> AuthFilter processing path: {}, method: {}", path, request.getMethod());

        // 2. Allow whitelisted endpoints without a token
        if (isWhitelisted(path)) {
            org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).info("===> Path {} is whitelisted, skipping auth", path);
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Read authToken cookie
        java.util.Enumeration<String> headerNames = request.getHeaderNames();
        StringBuilder sb = new StringBuilder();
        while (headerNames.hasMoreElements()) {
            String h = headerNames.nextElement();
            sb.append(h).append("=").append(request.getHeader(h)).append(" | ");
        }
        org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).info("===> Headers received: {}", sb.toString());
        org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).info("===> Cookies count: {}", (request.getCookies() != null ? request.getCookies().length : "null"));

        String token = extractAuthToken(request);
        org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).info("===> Extracted token: {}", (token != null ? token.substring(0, Math.min(15, token.length())) + "..." : "NULL"));

        if (token == null || token.isBlank()) {
            org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).warn("===> Token is NULL or blank for path {}", path);
            sendJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        // Check JWT validity & expiration
        if (!jwtTokenProvider.validateToken(token)) {
            org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).warn("===> JWT validation failed for token");
            sendJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
            return;
        }

        // Check if token exists in tokens table and has not expired
        Optional<Token> tokenOpt = tokenRepository.findByToken(token);
        if (tokenOpt.isEmpty() || tokenOpt.get().getExpiryTime().isBefore(Instant.now())) {
            org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).warn("===> Token not found in DB or expired. Found: {}", tokenOpt.isPresent());
            sendJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
            return;
        }

        User user = tokenOpt.get().getUser();
        org.slf4j.LoggerFactory.getLogger(AuthenticationFilter.class).info("===> Successfully authenticated user: {}, role: {}", user.getUsername(), user.getRole());

        // 4. Role check for /admin endpoints
        if (path.startsWith("/admin")) {
            if (user.getRole() == null || !Role.ADMIN.equals(user.getRole())) {
                sendJsonError(response, HttpServletResponse.SC_FORBIDDEN, "Admin access required");
                return;
            }
        }

        // 5. Attach logged-in user to the request
        request.setAttribute("currentUser", user);
        request.setAttribute("user", user);

        // Populate Spring Security Context
        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + (user.getRole() != null ? user.getRole().name() : "CUSTOMER"))
        );
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                user, null, authorities
        );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    private boolean isWhitelisted(String path) {
        return path.equals("/api/users/register") ||
               path.equals("/api/auth/login") ||
               path.startsWith("/api/v1/auth/") ||
               path.startsWith("/api/payments/webhook/") ||
               path.startsWith("/swagger-ui") ||
               path.startsWith("/api-docs") ||
               path.startsWith("/v3/api-docs");
    }

    private String extractAuthToken(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if ("authToken".equalsIgnoreCase(c.getName())) {
                    return c.getValue();
                }
            }
        }

        // Direct parse of raw Cookie header for compatibility across HTTP clients
        String cookieHeader = request.getHeader("Cookie");
        if (cookieHeader != null && !cookieHeader.isBlank()) {
            for (String cookie : cookieHeader.split(";")) {
                String[] parts = cookie.trim().split("=", 2);
                if (parts.length == 2 && "authToken".equalsIgnoreCase(parts[0].trim())) {
                    return parts[1].trim();
                }
            }
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }

    private boolean isAllowedOrigin(String origin) {
        if (allowedOrigins == null) return false;
        return Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .anyMatch(allowed -> allowed.equalsIgnoreCase(origin) || allowed.equals("*"));
    }

    private void sendJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String json = String.format("{\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}",
                status,
                status == 403 ? "Forbidden" : "Unauthorized",
                message);
        response.getWriter().write(json);
    }
}
