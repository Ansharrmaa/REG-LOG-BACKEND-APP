package com.auth.reglog.util;

import com.auth.reglog.config.JwtConfig;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Utility for creating and clearing the authToken HttpOnly cookie.
 */
@Component
public class CookieUtil {

    private final JwtConfig jwtConfig;

    public CookieUtil(JwtConfig jwtConfig) {
        this.jwtConfig = jwtConfig;
    }

    /**
     * Set the authToken HttpOnly cookie with the given JWT value.
     */
    public void addAuthCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        // Standard Servlet Cookie
        Cookie servletCookie = new Cookie("authToken", token);
        servletCookie.setHttpOnly(true);
        servletCookie.setSecure(jwtConfig.isCookieSecure());
        servletCookie.setPath("/");
        servletCookie.setMaxAge(maxAgeSeconds);
        response.addCookie(servletCookie);

        // Spring ResponseCookie for modern browsers (SameSite attribute)
        ResponseCookie cookie = ResponseCookie.from("authToken", token)
                .httpOnly(true)
                .secure(jwtConfig.isCookieSecure())
                .path("/")
                .maxAge(maxAgeSeconds)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * Clear the authToken cookie in the browser.
     */
    public void clearAuthCookie(HttpServletResponse response) {
        Cookie servletCookie = new Cookie("authToken", "");
        servletCookie.setHttpOnly(true);
        servletCookie.setSecure(jwtConfig.isCookieSecure());
        servletCookie.setPath("/");
        servletCookie.setMaxAge(0);
        response.addCookie(servletCookie);

        ResponseCookie cookie = ResponseCookie.from("authToken", "")
                .httpOnly(true)
                .secure(jwtConfig.isCookieSecure())
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
