package com.auth.reglog.controller;

import com.auth.reglog.dto.request.UserRegisterRequest;
import com.auth.reglog.dto.response.AuthResponse;
import com.auth.reglog.dto.response.UserRegisteredResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controller for user registration and profile operations.
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User registration and profile APIs")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * User registration API.
     * Accepts username, email, password.
     * Returns 201 on success, 400 on failure. Never returns password.
     */
    @PostMapping("/register")
    @Operation(summary = "Register user", description = "Register a new customer account")
    public ResponseEntity<UserRegisteredResponse> register(@Valid @RequestBody UserRegisterRequest request) {
        UserRegisteredResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Returns current user's username and role.
     */
    @GetMapping("/me")
    @Operation(summary = "Get current user", description = "Returns the authenticated user's safe profile details")
    public ResponseEntity<AuthResponse> getCurrentUser(HttpServletRequest request) {
        User user = (User) request.getAttribute("currentUser");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        AuthResponse res = new AuthResponse(
                user.getId(),
                user.getUsername(),
                user.getRole().name(),
                user.getEmail(),
                user.getFullName(),
                user.getMobileNumber()
        );
        res.setAdminTier(user.getEffectiveAdminTier());
        res.setAdminPermissions(user.getEffectiveAdminPermissionList());
        return ResponseEntity.ok(res);
    }
}
