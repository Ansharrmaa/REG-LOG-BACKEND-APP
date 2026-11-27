package com.auth.reglog.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Authentication response returning username and role. Never includes password.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthResponse {

    private String username;
    private String role;
    private String message;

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
}
