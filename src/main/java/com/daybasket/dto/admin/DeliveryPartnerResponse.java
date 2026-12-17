package com.daybasket.dto.admin;

import java.time.LocalDateTime;

public record DeliveryPartnerResponse(
    Long userId,
    String fullName,
    String email,
    String phone,
    Boolean isActive,
    LocalDateTime registeredAt,
    Long assignedOrders,
    Long completedDeliveries
) {}