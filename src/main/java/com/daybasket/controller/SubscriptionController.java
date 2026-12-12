package com.daybasket.controller;

import com.daybasket.dto.subscription.CreateSubscriptionRequest;
import com.daybasket.dto.subscription.SubscriptionResponse;
import com.daybasket.service.SubscriptionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
@PreAuthorize("hasRole('CUSTOMER')")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(
            SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    // Create a new recurring subscription.
    @PostMapping
    public ResponseEntity<SubscriptionResponse> createSubscription(
            Authentication authentication,
            @Valid @RequestBody CreateSubscriptionRequest request) {

        SubscriptionResponse response =
                subscriptionService.createSubscription(
                        authentication.getName(),
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all subscriptions belonging to the logged-in customer.
    @GetMapping("/my-subscriptions")
    public ResponseEntity<List<SubscriptionResponse>> getMySubscriptions(
            Authentication authentication) {

        return ResponseEntity.ok(
                subscriptionService.getMySubscriptions(
                        authentication.getName()
                )
        );
    }

    // Pause an active subscription.
    @PatchMapping("/{subscriptionId}/pause")
    public ResponseEntity<SubscriptionResponse> pauseSubscription(
            Authentication authentication,
            @PathVariable Long subscriptionId) {

        return ResponseEntity.ok(
                subscriptionService.pauseSubscription(
                        authentication.getName(),
                        subscriptionId
                )
        );
    }

    // Resume a paused subscription.
    @PatchMapping("/{subscriptionId}/resume")
    public ResponseEntity<SubscriptionResponse> resumeSubscription(
            Authentication authentication,
            @PathVariable Long subscriptionId) {

        return ResponseEntity.ok(
                subscriptionService.resumeSubscription(
                        authentication.getName(),
                        subscriptionId
                )
        );
    }

    // Cancel a subscription.
    @PatchMapping("/{subscriptionId}/cancel")
    public ResponseEntity<SubscriptionResponse> cancelSubscription(
            Authentication authentication,
            @PathVariable Long subscriptionId) {

        return ResponseEntity.ok(
                subscriptionService.cancelSubscription(
                        authentication.getName(),
                        subscriptionId
                )
        );
    }
}