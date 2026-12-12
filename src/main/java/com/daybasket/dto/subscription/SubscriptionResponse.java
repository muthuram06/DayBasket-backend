package com.daybasket.dto.subscription;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SubscriptionResponse(

        Long id,
        Long productId,
        String productName,
        String productSku,
        Integer quantity,
        String unit,
        String scheduleType,
        List<String> daysOfWeek,
        String status,
        LocalDate startDate,
        LocalDate endDate,
        Long addressId,
        String deliveryAddress,
        LocalDateTime createdAt

) {
}