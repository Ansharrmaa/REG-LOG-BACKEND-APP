package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminUserService;
import com.auth.reglog.dto.request.AdminModifyUserRequest;
import com.auth.reglog.dto.request.CreateAdminRequest;
import com.auth.reglog.dto.response.AdminUserResponse;
import com.auth.reglog.dto.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> listUsers() {
        List<AdminUserResponse> users = adminUserService.listUsers();
        return ResponseEntity.ok(ApiResponse.of("Users retrieved successfully", users));
    }

    @PostMapping("/create-admin")
    public ResponseEntity<ApiResponse> createAdmin(@Valid @RequestBody CreateAdminRequest request) {
        AdminUserResponse created = adminUserService.createAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of("New admin account created successfully", created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> viewUser(@PathVariable("id") Long id) {
        AdminUserResponse user = adminUserService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.of("User retrieved successfully", user));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> modifyUser(
            @PathVariable("id") Long id,
            @Valid @RequestBody AdminModifyUserRequest request
    ) {
        AdminUserResponse updated = adminUserService.modifyUser(id, request);
        return ResponseEntity.ok(ApiResponse.of("User updated successfully", updated));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse> updateUserStatus(
            @PathVariable("id") Long id,
            @RequestBody java.util.Map<String, Boolean> body
    ) {
        boolean active = body != null && Boolean.TRUE.equals(body.get("active"));
        AdminUserResponse updated = adminUserService.setUserActiveStatus(id, active);
        return ResponseEntity.ok(ApiResponse.of(
                active ? "Account reactivated" : "Account suspended",
                updated
        ));
    }
}
