package com.auth.reglog.adminservices;

import com.auth.reglog.dto.request.AdminModifyUserRequest;
import com.auth.reglog.dto.response.AdminUserResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin service for viewing and modifying user accounts (never returns passwords).
 */
@Service
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "User not found"));
        return toAdminUserResponse(user);
    }

    @Transactional
    public AdminUserResponse modifyUser(Long userId, AdminModifyUserRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "User not found"));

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
