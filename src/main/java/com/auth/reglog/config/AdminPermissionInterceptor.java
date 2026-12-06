package com.auth.reglog.config;

import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

@Component
public class AdminPermissionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        User user = (User) request.getAttribute("currentUser");
        if (user == null || user.getRole() != Role.ADMIN) {
            return true;
        }
        if (!user.isActive()) {
            throw new AuthException(HttpStatus.FORBIDDEN, "Your admin account is currently suspended.");
        }
        if ("MAIN_ADMIN".equals(user.getEffectiveAdminTier())) {
            return true;
        }

        String path = request.getRequestURI();
        String required = resolveRequiredPermission(path);
        if (required == null) {
            return true;
        }
        List<String> granted = user.getEffectiveAdminPermissionList();
        if (!granted.contains(required)) {
            throw new AuthException(
                    HttpStatus.FORBIDDEN,
                    "Sub-Admin access restricted: Main Admin has not granted '" + required + "' permission."
            );
        }
        return true;
    }

    private String resolveRequiredPermission(String path) {
        if (path == null) return null;
        if (path.startsWith("/admin/products")) return "INVENTORY";
        if (path.startsWith("/admin/orders")) return "ORDERS";
        if (path.startsWith("/admin/coupons")) return "PROMOTIONS";
        if (path.startsWith("/admin/support")) return "SUPPORT";
        if (path.startsWith("/admin/reports")) return "REPORTS";
        if (path.startsWith("/admin/chat")) return "ASK_AI";
        if (path.startsWith("/admin/users")) return "USERS";
        if (path.startsWith("/admin/audit-logs")) return "AUDIT_LOGS";
        return null;
    }
}
