package com.auth.reglog.dto.request;

import com.auth.reglog.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AdminModifyUserRequest {

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    private String email;

    @NotNull(message = "Role is required")
    private Role role;

    private String adminTier;

    private java.util.List<String> adminPermissions;

    private Boolean active;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getAdminTier() { return adminTier; }
    public void setAdminTier(String adminTier) { this.adminTier = adminTier; }
    public java.util.List<String> getAdminPermissions() { return adminPermissions; }
    public void setAdminPermissions(java.util.List<String> adminPermissions) { this.adminPermissions = adminPermissions; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
