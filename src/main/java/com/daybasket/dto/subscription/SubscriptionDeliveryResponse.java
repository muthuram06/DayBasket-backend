package com.daybasket.dto.subscription;

import java.time.LocalDate;

public record SubscriptionDeliveryResponse(
        Long deliveryId,
        Long subscriptionId,
        String productName,
        Integer quantity,
        String unit,
        LocalDate deliveryDate,
        String status,
        Long orderId,
        String failureReason
) {}