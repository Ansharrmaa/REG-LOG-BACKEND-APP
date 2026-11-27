package com.auth.reglog.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Public representation of registered user. Never exposes password.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserRegisteredResponse {

    private Long id;
    private String username;
    private String email;
    private String role;
    private Instant createdAt;

    public UserRegisteredResponse() {
    }

    public UserRegisteredResponse(Long id, String username, String email, String role, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
