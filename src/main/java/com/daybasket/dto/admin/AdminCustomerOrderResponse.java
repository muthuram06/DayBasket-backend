package com.daybasket.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdminCustomerOrderResponse(
    Long orderId,
    String orderNumber,
    BigDecimal totalAmount,
    String status,
    String paymentMethod,
    String paymentStatus,
    String deliveryAddress,
    LocalDateTime createdAt,
    List<AdminCustomerOrderItemResponse> items
) {}