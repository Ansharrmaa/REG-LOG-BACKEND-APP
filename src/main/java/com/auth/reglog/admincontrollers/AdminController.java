package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for administrative management.
 * All /admin/** routes require the ADMIN role (enforced by AuthenticationFilter).
 */
@RestController
@RequestMapping("/admin")
@Tag(name = "Admin", description = "Administrative operations restricted to ADMIN role")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Admin dashboard stats", description = "Returns system stats. Requires ADMIN role.")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        Map<String, Object> stats = adminService.getDashboardStats();
        return ResponseEntity.ok(stats);
    }
}
