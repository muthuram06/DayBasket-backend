package com.daybasket.controller.admin;

import com.daybasket.dto.admin.AdminCustomerDetailResponse;
import com.daybasket.dto.admin.AdminCustomerResponse;
import com.daybasket.dto.admin.UpdateCustomerStatusRequest;
import com.daybasket.service.admin.AdminCustomerService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final AdminCustomerService adminCustomerService;

    public AdminCustomerController(
            AdminCustomerService adminCustomerService) {

        this.adminCustomerService = adminCustomerService;
    }

    // =====================================================
    // 1. GET ALL CUSTOMERS
    // ADMIN and DEMO_ADMIN
    // GET /api/admin/customers
    // Optional: ?search=muthu&active=true
    // =====================================================

    @PreAuthorize("hasAnyRole('ADMIN', 'DEMO_ADMIN')")
    @GetMapping
    public ResponseEntity<List<AdminCustomerResponse>> getCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active) {

        List<AdminCustomerResponse> customers =
                adminCustomerService.getCustomers(search, active);

        return ResponseEntity.ok(customers);
    }

    // =====================================================
    // 2. GET CUSTOMER DETAILS
    // ADMIN and DEMO_ADMIN
    // GET /api/admin/customers/{customerId}
    // =====================================================

    @PreAuthorize("hasAnyRole('ADMIN', 'DEMO_ADMIN')")
    @GetMapping("/{customerId}")
    public ResponseEntity<AdminCustomerDetailResponse> getCustomerDetails(
            @PathVariable Long customerId) {

        AdminCustomerDetailResponse response =
                adminCustomerService.getCustomerDetails(customerId);

        return ResponseEntity.ok(response);
    }

    // =====================================================
    // 3. ACTIVATE / DEACTIVATE CUSTOMER
    // ADMIN ONLY
    // PATCH /api/admin/customers/{customerId}/status
    // =====================================================

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{customerId}/status")
    public ResponseEntity<AdminCustomerResponse> updateCustomerStatus(
            @PathVariable Long customerId,
            @RequestBody(required = false)
            UpdateCustomerStatusRequest request) {

        if (request == null || request.active() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Active status is required"
            );
        }

        AdminCustomerResponse response =
                adminCustomerService.updateCustomerStatus(
                        customerId,
                        request.active()
                );

        return ResponseEntity.ok(response);
    }
}