package com.daybasket.controller;

import com.daybasket.dto.subscription.CreateSubscriptionRequest;
import com.daybasket.dto.subscription.SubscriptionResponse;
import com.daybasket.dto.subscription.SubscriptionDeliveryResponse;
import com.daybasket.dto.subscription.UpdateSubscriptionRequest;

import com.daybasket.service.SubscriptionService;
import com.daybasket.service.CustomerSubscriptionDeliveryService;
import com.daybasket.service.CustomerSubscriptionEditService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
@PreAuthorize("hasRole('CUSTOMER')")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final CustomerSubscriptionDeliveryService deliveryService;
    private final CustomerSubscriptionEditService editService;

    public SubscriptionController(
            SubscriptionService subscriptionService,
            CustomerSubscriptionDeliveryService deliveryService,
            CustomerSubscriptionEditService editService) {

        this.subscriptionService = subscriptionService;
        this.deliveryService = deliveryService;
        this.editService = editService;
    }

    // --------------------------------------------------
    // CREATE SUBSCRIPTION
    // --------------------------------------------------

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

    // --------------------------------------------------
    // GET CUSTOMER SUBSCRIPTIONS
    // --------------------------------------------------

    @GetMapping("/my-subscriptions")
    public ResponseEntity<List<SubscriptionResponse>> getMySubscriptions(
            Authentication authentication) {

        return ResponseEntity.ok(
                subscriptionService.getMySubscriptions(
                        authentication.getName()
                )
        );
    }

    // --------------------------------------------------
    // UPDATE SUBSCRIPTION
    // --------------------------------------------------

    @PutMapping("/{subscriptionId}")
    public ResponseEntity<SubscriptionResponse> updateSubscription(
            Authentication authentication,
            @PathVariable Long subscriptionId,
            @Valid @RequestBody UpdateSubscriptionRequest request) {

        return ResponseEntity.ok(
                editService.updateSubscription(
                        authentication.getName(),
                        subscriptionId,
                        request
                )
        );
    }

    // --------------------------------------------------
    // PAUSE SUBSCRIPTION
    // --------------------------------------------------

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

    // --------------------------------------------------
    // RESUME SUBSCRIPTION
    // --------------------------------------------------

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

    // --------------------------------------------------
    // CANCEL SUBSCRIPTION
    // --------------------------------------------------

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

    // --------------------------------------------------
    // UPCOMING DELIVERIES
    // --------------------------------------------------

    @GetMapping("/{subscriptionId}/upcoming-deliveries")
    public ResponseEntity<List<SubscriptionDeliveryResponse>>
    getUpcomingDeliveries(
            Authentication authentication,
            @PathVariable Long subscriptionId) {

        return ResponseEntity.ok(
                deliveryService.getUpcomingDeliveries(
                        authentication.getName(),
                        subscriptionId
                )
        );
    }

    // --------------------------------------------------
    // DELIVERY HISTORY
    // --------------------------------------------------

    @GetMapping("/{subscriptionId}/delivery-history")
    public ResponseEntity<List<SubscriptionDeliveryResponse>>
    getDeliveryHistory(
            Authentication authentication,
            @PathVariable Long subscriptionId) {

        return ResponseEntity.ok(
                deliveryService.getDeliveryHistory(
                        authentication.getName(),
                        subscriptionId
                )
        );
    }

    // --------------------------------------------------
    // SKIP DELIVERY
    // --------------------------------------------------

    @PatchMapping("/{subscriptionId}/skip-delivery")
    public ResponseEntity<SubscriptionDeliveryResponse> skipDelivery(
            Authentication authentication,
            @PathVariable Long subscriptionId,
            @RequestParam LocalDate deliveryDate) {

        return ResponseEntity.ok(
                deliveryService.skipDelivery(
                        authentication.getName(),
                        subscriptionId,
                        deliveryDate
                )
        );
    }
}