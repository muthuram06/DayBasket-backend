package com.daybasket.controller.admin;

import com.daybasket.dto.admin.CreateDeliveryPartnerRequest;
import com.daybasket.dto.admin.DeliveryPartnerResponse;
import com.daybasket.dto.admin.UpdateDeliveryPartnerRequest;

import com.daybasket.service.admin.DeliveryPartnerService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/delivery/partner-management")
@PreAuthorize("hasRole('ADMIN')")
public class DeliveryPartnerController {

    private final DeliveryPartnerService deliveryPartnerService;

    public DeliveryPartnerController(
            DeliveryPartnerService deliveryPartnerService) {

        this.deliveryPartnerService = deliveryPartnerService;
    }

    // ==========================================
    // 1. GET ALL PARTNERS
    // ==========================================

    @GetMapping
    public ResponseEntity<List<DeliveryPartnerResponse>> getAllPartners() {

        return ResponseEntity.ok(
            deliveryPartnerService.getAllPartners()
        );
    }

    // ==========================================
    // 2. GET PARTNER DETAILS
    // ==========================================

    @GetMapping("/{partnerId}")
    public ResponseEntity<DeliveryPartnerResponse> getPartner(
            @PathVariable Long partnerId) {

        return ResponseEntity.ok(
            deliveryPartnerService.getPartner(partnerId)
        );
    }

    // ==========================================
    // 3. REGISTER PARTNER
    // ==========================================

    @PostMapping
    public ResponseEntity<DeliveryPartnerResponse> createPartner(
            @RequestBody CreateDeliveryPartnerRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            deliveryPartnerService.createPartner(request)
        );
    }

    // ==========================================
    // 4. UPDATE PARTNER
    // ==========================================

    @PutMapping("/{partnerId}")
    public ResponseEntity<DeliveryPartnerResponse> updatePartner(
            @PathVariable Long partnerId,
            @RequestBody UpdateDeliveryPartnerRequest request) {

        return ResponseEntity.ok(
            deliveryPartnerService.updatePartner(partnerId, request)
        );
    }

    // ==========================================
    // 5. ACTIVATE / DEACTIVATE PARTNER
    // ==========================================

    @PatchMapping("/{partnerId}/status")
    public ResponseEntity<DeliveryPartnerResponse> updatePartnerStatus(
            @PathVariable Long partnerId,
            @RequestBody Map<String, Boolean> request) {

        Boolean active = request == null
            ? null
            : request.get("active");

        return ResponseEntity.ok(
            deliveryPartnerService.updatePartnerStatus(
                partnerId,
                active
            )
        );
    }

    // ==========================================
    // 6. RESET DELIVERY PARTNER PASSWORD
    // ==========================================

    @PatchMapping("/{partnerId}/password")
    public ResponseEntity<Map<String, String>> resetPartnerPassword(
            @PathVariable Long partnerId,
            @RequestBody Map<String, String> request) {

        String newPassword = request == null
            ? null
            : request.get("newPassword");

        deliveryPartnerService.resetPartnerPassword(
            partnerId,
            newPassword
        );

        return ResponseEntity.ok(
            Map.of("message", "Delivery partner password reset successfully")
        );
    }

    // ==========================================
    // 7. GET PARTNER EARNINGS
    // ==========================================

    @GetMapping("/{partnerId}/earnings")
    public ResponseEntity<Map<String, Object>> getPartnerEarnings(
            @PathVariable Long partnerId) {

        return ResponseEntity.ok(
            deliveryPartnerService.getPartnerEarnings(partnerId)
        );
    }

    // ==========================================
    // 8. UPDATE PARTNER EARNING RATE
    // ==========================================

    @PatchMapping("/{partnerId}/earning-rate")
    public ResponseEntity<Map<String, Object>> updateEarningRate(
            @PathVariable Long partnerId,
            @RequestBody Map<String, BigDecimal> request) {

        BigDecimal earningRate = request == null
            ? null
            : request.get("earningRate");

        return ResponseEntity.ok(
            deliveryPartnerService.updateEarningRate(
                partnerId,
                earningRate
            )
        );
    }

    // ==========================================
    // 9. RECORD PARTNER PAYMENT
    // ==========================================

    @PostMapping("/{partnerId}/payments")
    public ResponseEntity<Map<String, Object>> recordPartnerPayment(
            @PathVariable Long partnerId,
            @RequestBody Map<String, Object> request,
            Authentication authentication) {

        if (request == null) {
            throw new IllegalArgumentException(
                "Payment details are required"
            );
        }

        Object amountValue = request.get("amount");

        BigDecimal amount = null;

        if (amountValue instanceof BigDecimal decimal) {
            amount = decimal;
        } else if (amountValue instanceof Number number) {
            amount = new BigDecimal(number.toString());
        } else if (amountValue instanceof String value
                && !value.isBlank()) {
            try {
                amount = new BigDecimal(value.trim());
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(
                    "Enter a valid payment amount"
                );
            }
        }

        String paymentMethod =
            request.get("paymentMethod") instanceof String value
                ? value
                : null;

        String referenceNumber =
            request.get("referenceNumber") instanceof String value
                ? value
                : null;

        String notes =
            request.get("notes") instanceof String value
                ? value
                : null;

        return ResponseEntity.status(HttpStatus.CREATED).body(
            deliveryPartnerService.recordPartnerPayment(
                partnerId,
                amount,
                paymentMethod,
                referenceNumber,
                notes,
                authentication.getName()
            )
        );
    }
}