package com.daybasket.controller.admin;

import com.daybasket.service.admin.AdminSubscriptionService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/subscriptions")
public class AdminSubscriptionController {

    private final AdminSubscriptionService adminSubscriptionService;

    public AdminSubscriptionController(
            AdminSubscriptionService adminSubscriptionService) {

        this.adminSubscriptionService = adminSubscriptionService;
    }

    // View all subscriptions or filter by status.
    @GetMapping
    public List<Map<String, Object>> getSubscriptions(
            @RequestParam(required = false) String status) {

        return adminSubscriptionService.getSubscriptions(status);
    }

    // View deliveries by optional date and status.
    @GetMapping("/deliveries")
    public List<Map<String, Object>> getDeliveries(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(required = false) String status) {

        return adminSubscriptionService.getDeliveries(date, status);
    }

    @PatchMapping("/{id}/pause")
    public Map<String, String> pauseSubscription(
            @PathVariable Long id) {

        return adminSubscriptionService.pauseSubscription(id);
    }

    @PatchMapping("/{id}/resume")
    public Map<String, String> resumeSubscription(
            @PathVariable Long id) {

        return adminSubscriptionService.resumeSubscription(id);
    }

    @PatchMapping("/{id}/cancel")
    public Map<String, String> cancelSubscription(
            @PathVariable Long id) {

        return adminSubscriptionService.cancelSubscription(id);
    }

    // Retry a failed delivery.
    @PostMapping("/deliveries/{deliveryId}/retry")
    public Map<String, String> retryFailedDelivery(
            @PathVariable Long deliveryId) {

        return adminSubscriptionService.retryFailedDelivery(deliveryId);
    }
}