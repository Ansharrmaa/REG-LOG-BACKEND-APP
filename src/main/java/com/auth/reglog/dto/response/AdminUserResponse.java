package com.auth.reglog.dto.response;

import com.auth.reglog.entity.Role;
import java.time.Instant;

/**
 * Admin user view DTO. Explicitly excludes password and sensitive credentials.
 */
public class AdminUserResponse {

    private Long id;
    private String username;
    private String email;
    private Role role;
    private String adminTier;
    private java.util.List<String> adminPermissions;
    private boolean active = true;
    private Instant createdAt;

    public AdminUserResponse() {}

    public AdminUserResponse(Long id, String username, String email, Role role, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
        this.createdAt = createdAt;
    }

    public AdminUserResponse(Long id, String username, String email, Role role,
                             String adminTier, java.util.List<String> adminPermissions,
                             boolean active, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
        this.adminTier = adminTier;
        this.adminPermissions = adminPermissions;
        this.active = active;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getAdminTier() { return adminTier; }
    public void setAdminTier(String adminTier) { this.adminTier = adminTier; }
    public java.util.List<String> getAdminPermissions() { return adminPermissions; }
    public void setAdminPermissions(java.util.List<String> adminPermissions) { this.adminPermissions = adminPermissions; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
