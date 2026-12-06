package com.auth.reglog.controller;

import com.auth.reglog.dto.request.ChangePasswordRequest;
import com.auth.reglog.dto.request.GoogleLoginRequest;
import com.auth.reglog.dto.request.UserLoginRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.AuthResponse;
import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.Token;
import com.auth.reglog.entity.User;
import com.auth.reglog.repository.TokenRepository;
import com.auth.reglog.repository.UserRepository;
import com.auth.reglog.security.JwtTokenProvider;
import com.auth.reglog.service.GoogleAuthService;
import com.auth.reglog.util.CookieUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * Controller for authentication endpoints at /api/auth.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Authentication endpoints: login and logout")
public class ApiAuthController {

    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CookieUtil cookieUtil;
    private final GoogleAuthService googleAuthService;

    public ApiAuthController(
            UserRepository userRepository,
            TokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            CookieUtil cookieUtil,
            GoogleAuthService googleAuthService
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.cookieUtil = cookieUtil;
        this.googleAuthService = googleAuthService;
    }

    /**
     * User Login API:
     * Checks username and BCrypt password.
     * If either is wrong, returns 401 with "Invalid username or password".
     * If correct:
     * - Generates signed JWT with username, role, 1-hour expiry
     * - Saves token in tokens table
     * - Sends it in an HttpOnly cookie named authToken
     * - Returns username and role
     */
    @PostMapping("/login")
    @Operation(summary = "Login with JWT", description = "Authenticates user, issues 1-hour authToken cookie, returns username and role")
    @Transactional
    public ResponseEntity<?> login(
            @Valid @RequestBody UserLoginRequest request,
            HttpServletResponse response
    ) {
        String username = request.getUsername().trim();
        Optional<User> userOpt = userRepository.findByUsername(username);

        // Fallback check by email if username doesn't match directly
        if (userOpt.isEmpty()) {
            userOpt = userRepository.findByEmail(username.toLowerCase());
        }

        // Fallback check by numeric user ID if digits were entered
        if (userOpt.isEmpty() && username.matches("^\\d+$")) {
            try {
                userOpt = userRepository.findById(Long.parseLong(username));
            } catch (NumberFormatException ignored) {
            }
        }

        if (userOpt.isEmpty() || !passwordEncoder.matches(request.getPassword(), userOpt.get().getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid username or password"));
        }

        User user = userOpt.get();
        if (!user.isActive()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Your account has been suspended by the Main Admin."));
        }
        String roleStr = user.getRole() != null ? user.getRole().name() : Role.CUSTOMER.name();

        // 1-hour expiry
        Instant expiryTime = Instant.now().plus(Duration.ofHours(1));
        String tokenStr = jwtTokenProvider.generateToken(user.getUsername(), roleStr);

        // Save token in tokens table
        Token tokenEntity = new Token(user, tokenStr, expiryTime);
        tokenRepository.save(tokenEntity);

        // Send HttpOnly cookie named authToken
        cookieUtil.addAuthCookie(response, tokenStr, 3600);

        AuthResponse authRes = new AuthResponse(
                user.getId(),
                user.getUsername(),
                roleStr,
                user.getEmail(),
                user.getFullName(),
                user.getMobileNumber()
        );
        authRes.setAdminTier(user.getEffectiveAdminTier());
        authRes.setAdminPermissions(user.getEffectiveAdminPermissionList());
        authRes.setAccessToken(tokenStr);
        return ResponseEntity.ok(authRes);
    }

    @GetMapping("/google-client-id")
    @Operation(summary = "Fetch configured Google OAuth Client ID", description = "Returns public Google Client ID if configured.")
    public ResponseEntity<Map<String, String>> googleClientId() {
        return ResponseEntity.ok(Map.of("clientId", googleAuthService.getConfiguredClientId()));
    }

    @PostMapping("/google")
    @Operation(summary = "Sign in with Google", description = "Verifies Google ID token, provisions/matches customer account, and sets authToken cookie.")
    @Transactional
    public ResponseEntity<AuthResponse> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request,
            HttpServletResponse response
    ) {
        User user = googleAuthService.authenticateWithGoogleIdToken(request.getCredential());
        String roleStr = user.getRole() != null ? user.getRole().name() : Role.CUSTOMER.name();

        Instant expiryTime = Instant.now().plus(Duration.ofHours(1));
        String tokenStr = jwtTokenProvider.generateToken(user.getUsername(), roleStr);

        Token tokenEntity = new Token(user, tokenStr, expiryTime);
        tokenRepository.save(tokenEntity);
        cookieUtil.addAuthCookie(response, tokenStr, 3600);

        AuthResponse authRes = new AuthResponse(
                user.getId(),
                user.getUsername(),
                roleStr,
                user.getEmail(),
                user.getFullName(),
                user.getMobileNumber()
        );
        authRes.setAdminTier(user.getEffectiveAdminTier());
        authRes.setAdminPermissions(user.getEffectiveAdminPermissionList());
        authRes.setAccessToken(tokenStr);
        return ResponseEntity.ok(authRes);
    }

    /**
     * Logout API:
     * Reads authToken cookie, deletes that token from tokens table,
     * and clears the cookie in the browser.
     */
    @PostMapping("/logout")
    @Operation(summary = "Logout user", description = "Deletes token from tokens table and clears authToken cookie")
    @Transactional
    public ResponseEntity<Map<String, String>> logout(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String token = null;
        if (request.getCookies() != null) {
            token = Arrays.stream(request.getCookies())
                    .filter(c -> "authToken".equals(c.getName()) || "AUTH_TOKEN".equals(c.getName()))
                    .map(Cookie::getValue)
                    .findFirst()
                    .orElse(null);
        }

        if ((token == null || token.isBlank())) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7).trim();
            }
        }

        if (token != null && !token.isBlank()) {
            tokenRepository.deleteByToken(token);
        }

        cookieUtil.clearAuthCookie(response);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    /**
     * Change Password API:
     * Verifies current password for the authenticated user, hashes and saves new password,
     * revokes all active JWT sessions, and clears the authToken cookie.
     */
    @PostMapping("/change-password")
    @Operation(summary = "Change password", description = "Changes authenticated user's password and revokes sessions")
    @Transactional
    public ResponseEntity<?> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse response
    ) {
        Object attr = servletRequest.getAttribute("currentUser");
        if (!(attr instanceof User currentUser)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Authentication required"));
        }

        User user = userRepository.findById(currentUser.getId()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "User session not found"));
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Current password is incorrect"));
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Revoke all active sessions so old tokens can no longer be used
        tokenRepository.deleteByUser(user);
        cookieUtil.clearAuthCookie(response);

        return ResponseEntity.ok(ApiResponse.of("Password changed successfully. Please login again."));
    }
}
