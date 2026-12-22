package com.daybasket.controller.admin;

import com.daybasket.service.admin.AdminService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
@PreAuthorize("hasAnyRole('ADMIN', 'DEMO_ADMIN')")
public class AdminDashboardController {

    private final AdminService adminService;

    public AdminDashboardController(
            AdminService adminService) {

        this.adminService = adminService;
    }

    // =====================================================
    // ADMIN and DEMO_ADMIN
    // GET /api/admin/dashboard
    // =====================================================

    @GetMapping
    public Map<String, Object> getDashboard() {

        return adminService.getDashboard();
    }
}