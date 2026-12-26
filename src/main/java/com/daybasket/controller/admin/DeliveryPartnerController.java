package com.daybasket.controller.admin;

import com.daybasket.dto.admin.CreateDeliveryPartnerRequest;
import com.daybasket.dto.admin.DeliveryPartnerResponse;
import com.daybasket.dto.admin.UpdateDeliveryPartnerRequest;

import com.daybasket.service.admin.DeliveryPartnerService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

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

    // GET ALL PARTNERS
    @GetMapping
    public ResponseEntity<List<DeliveryPartnerResponse>> getAllPartners() {

        return ResponseEntity.ok(
            deliveryPartnerService.getAllPartners()
        );
    }

    // GET PARTNER DETAILS
    @GetMapping("/{partnerId}")
    public ResponseEntity<DeliveryPartnerResponse> getPartner(
            @PathVariable Long partnerId) {

        return ResponseEntity.ok(
            deliveryPartnerService.getPartner(partnerId)
        );
    }

    // REGISTER PARTNER
    @PostMapping
    public ResponseEntity<DeliveryPartnerResponse> createPartner(
            @RequestBody CreateDeliveryPartnerRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            deliveryPartnerService.createPartner(request)
        );
    }

    // UPDATE PARTNER
    @PutMapping("/{partnerId}")
    public ResponseEntity<DeliveryPartnerResponse> updatePartner(
            @PathVariable Long partnerId,
            @RequestBody UpdateDeliveryPartnerRequest request) {

        return ResponseEntity.ok(
            deliveryPartnerService.updatePartner(partnerId, request)
        );
    }

    // ACTIVATE / DEACTIVATE PARTNER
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

    // RESET DELIVERY PARTNER PASSWORD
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
}