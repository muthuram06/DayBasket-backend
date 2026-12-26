package com.daybasket.controller.partner;

import com.daybasket.service.partner.PartnerService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/partner")
@PreAuthorize("hasRole('DELIVERY_PARTNER')")
public class PartnerController {

    private final PartnerService partnerService;

    public PartnerController(PartnerService partnerService) {
        this.partnerService = partnerService;
    }

    // ==========================================
    // 1. PARTNER PROFILE
    // ==========================================

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(
            Authentication authentication) {

        return ResponseEntity.ok(
            partnerService.getProfile(authentication.getName())
        );
    }

    // ==========================================
    // 2. DASHBOARD
    // ==========================================

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard(
            Authentication authentication) {

        return ResponseEntity.ok(
            partnerService.getDashboard(authentication.getName())
        );
    }

    // ==========================================
    // 3. ASSIGNED ORDERS
    // ==========================================

    @GetMapping("/orders")
    public ResponseEntity<List<Map<String, Object>>> getMyOrders(
            Authentication authentication) {

        return ResponseEntity.ok(
            partnerService.getMyOrders(authentication.getName())
        );
    }

    // ==========================================
    // 4. ORDER DETAILS
    // ==========================================

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrderDetails(
            Authentication authentication,
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
            partnerService.getOrderDetails(
                authentication.getName(),
                orderId
            )
        );
    }

    // ==========================================
    // 5. UPDATE DELIVERY STATUS
    // ==========================================

    @PatchMapping("/orders/{orderId}/status")
    public ResponseEntity<Map<String, String>> updateDeliveryStatus(
            Authentication authentication,
            @PathVariable Long orderId,
            @RequestBody Map<String, String> request) {

        String status = request == null
            ? null
            : request.get("status");

        return ResponseEntity.ok(
            partnerService.updateDeliveryStatus(
                authentication.getName(),
                orderId,
                status
            )
        );
    }

    // ==========================================
    // 6. DELIVERY HISTORY
    // ==========================================

    @GetMapping("/delivery-history")
    public ResponseEntity<List<Map<String, Object>>> getHistory(
            Authentication authentication) {

        return ResponseEntity.ok(
            partnerService.getDeliveryHistory(
                authentication.getName()
            )
        );
    }

    // ==========================================
    // 7. PARTNER EARNINGS
    // ==========================================

    @GetMapping("/earnings")
    public ResponseEntity<Map<String, Object>> getEarnings(
            Authentication authentication) {

        return ResponseEntity.ok(
            partnerService.getEarnings(
                authentication.getName()
            )
        );
    }
}