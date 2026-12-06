package com.auth.reglog.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Authentication response returning username and role. Never includes password.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthResponse {

    private Long id;
    private String username;
    private String role;
    private String email;
    private String fullName;
    private String mobileNumber;
    private String adminTier;
    private java.util.List<String> adminPermissions;
    private String message;
    private String accessToken;

    public AuthResponse() {
    }

    public AuthResponse(String username, String role) {
        this.username = username;
        this.role = role;
    }

    public AuthResponse(String username, String role, String message) {
        this.username = username;
        this.role = role;
        this.message = message;
    }

    public AuthResponse(Long id, String username, String role, String email, String fullName, String mobileNumber) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.email = email;
        this.fullName = fullName;
        this.mobileNumber = mobileNumber;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAdminTier() {
        return adminTier;
    }

    public void setAdminTier(String adminTier) {
        this.adminTier = adminTier;
    }

    public java.util.List<String> getAdminPermissions() {
        return adminPermissions;
    }

    public void setAdminPermissions(java.util.List<String> adminPermissions) {
        this.adminPermissions = adminPermissions;
    }
}
