package com.auth.reglog.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * User entity for e-commerce authentication and profile management.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role = Role.CUSTOMER;

    @Column(name = "full_name", length = 100)
    private String fullName;

    @Column(name = "mobile_number", length = 20)
    private String mobileNumber;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "admin_tier", length = 30)
    private String adminTier;

    @Column(name = "admin_permissions", length = 500)
    private String adminPermissions;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public User() {
    }

    public User(Long id, String username, String email, String password, Role role,
                String fullName, String mobileNumber, boolean active,
                Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.fullName = fullName;
        this.mobileNumber = mobileNumber;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String username;
        private String email;
        private String password;
        private Role role = Role.CUSTOMER;
        private String fullName;
        private String mobileNumber;
        private boolean active = true;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder passwordHash(String passwordHash) {
            this.password = passwordHash;
            return this;
        }

        public Builder role(Role role) {
            this.role = role;
            return this;
        }

        public Builder fullName(String fullName) {
            this.fullName = fullName;
            return this;
        }

        public Builder mobileNumber(String mobileNumber) {
            this.mobileNumber = mobileNumber;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public User build() {
            return new User(id, username, email, password, role, fullName, mobileNumber, active, createdAt, updatedAt);
        }
    }

    // Getters and Setters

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    /** Compatibility alias for legacy services */
    public String getPasswordHash() {
        return password;
    }

    public void setPasswordHash(String passwordHash) {
        this.password = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getAdminTier() {
        return adminTier;
    }

    public void setAdminTier(String adminTier) {
        this.adminTier = adminTier;
    }

    public String getAdminPermissions() {
        return adminPermissions;
    }

    public void setAdminPermissions(String adminPermissions) {
        this.adminPermissions = adminPermissions;
    }

    @Transient
    public String getEffectiveAdminTier() {
        if (this.role != Role.ADMIN) return null;
        return (this.adminTier == null || this.adminTier.isBlank()) ? "MAIN_ADMIN" : this.adminTier.trim().toUpperCase(java.util.Locale.ROOT);
    }

    @Transient
    public java.util.List<String> getEffectiveAdminPermissionList() {
        if (this.role != Role.ADMIN) return java.util.List.of();
        if ("MAIN_ADMIN".equals(getEffectiveAdminTier())) {
            return java.util.List.of("OVERVIEW", "INVENTORY", "ORDERS", "PROMOTIONS", "SUPPORT", "USERS", "REPORTS", "AUDIT_LOGS", "ASK_AI");
        }
        if (this.adminPermissions == null || this.adminPermissions.isBlank()) {
            return java.util.List.of("OVERVIEW");
        }
        java.util.List<String> list = new java.util.ArrayList<>();
        list.add("OVERVIEW");
        for (String p : this.adminPermissions.split(",")) {
            String trimmed = p.trim().toUpperCase(java.util.Locale.ROOT);
            if (!trimmed.isEmpty() && !list.contains(trimmed)) {
                list.add(trimmed);
            }
        }
        return list;
    }
}
