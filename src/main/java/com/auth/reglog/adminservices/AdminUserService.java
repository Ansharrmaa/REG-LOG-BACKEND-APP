package com.auth.reglog.adminservices;

import com.auth.reglog.dto.request.AdminModifyUserRequest;
import com.auth.reglog.dto.request.CreateAdminRequest;
import com.auth.reglog.dto.response.AdminUserResponse;
import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin service for viewing, creating admins, and modifying user accounts (never returns passwords).
 */
@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private AdminAuditLogService auditLogService;

    public AdminUserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Autowired(required = false)
    public void setAuditLogService(AdminAuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> listUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(this::toAdminUserResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "User not found"));
        return toAdminUserResponse(user);
    }

    @Transactional
    public AdminUserResponse createAdmin(CreateAdminRequest req) {
        String cleanUsername = req.getUsername().trim();
        String cleanEmail = req.getEmail().trim().toLowerCase();
        String cleanMobile = (req.getMobileNumber() != null && !req.getMobileNumber().trim().isEmpty())
                ? req.getMobileNumber().trim()
                : null;

        if (userRepository.existsByUsername(cleanUsername)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Username is already registered");
        }
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Email is already registered");
        }
        if (cleanMobile != null && userRepository.existsByMobileNumber(cleanMobile)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Mobile number is already registered");
        }

        User admin = User.builder()
                .username(cleanUsername)
                .email(cleanEmail)
                .fullName(req.getFullName().trim())
                .mobileNumber(cleanMobile)
                .password(passwordEncoder.encode(req.getPassword()))
                .role(Role.ADMIN)
                .active(true)
                .build();

        User saved = userRepository.save(admin);
        if (auditLogService != null) {
            auditLogService.record(
                    "CREATE_ADMIN",
                    "USER",
                    String.valueOf(saved.getId()),
                    "Provisioned ADMIN account " + saved.getUsername() + " (" + saved.getEmail() + ")"
            );
        }
        return toAdminUserResponse(saved);
    }

    @Transactional
    public AdminUserResponse modifyUser(Long userId, AdminModifyUserRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "User not found"));

        Authentication auth = SecurityContextHolder.getContext() != null
                ? SecurityContextHolder.getContext().getAuthentication()
                : null;
        String currentPrincipal = auth != null ? auth.getName() : null;
        if (currentPrincipal != null
                && (currentPrincipal.equalsIgnoreCase(user.getUsername()) || currentPrincipal.equalsIgnoreCase(user.getEmail()))
                && req.getRole() != Role.ADMIN) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "You cannot demote your own active admin account.");
        }

        String cleanUsername = req.getUsername().trim();
        String cleanEmail = req.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameAndIdNot(cleanUsername, userId)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Username is already used by another user");
        }
        if (userRepository.existsByEmailAndIdNot(cleanEmail, userId)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Email is already used by another user");
        }

        user.setUsername(cleanUsername);
        user.setEmail(cleanEmail);
        user.setRole(req.getRole());

        User saved = userRepository.save(user);
        if (auditLogService != null) {
            auditLogService.record(
                    "MODIFY_USER",
                    "USER",
                    String.valueOf(saved.getId()),
                    "Updated user " + saved.getUsername() + " -> role=" + saved.getRole()
            );
        }
        return toAdminUserResponse(saved);
    }

    private AdminUserResponse toAdminUserResponse(User u) {
        return new AdminUserResponse(
            u.getId(),
            u.getUsername(),
            u.getEmail(),
            u.getRole(),
            u.getCreatedAt()
        );
    }
}
