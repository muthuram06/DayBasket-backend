package com.daybasket.dto.admin;

import java.math.BigDecimal;

public record AdminCustomerOrderItemResponse(
    Long orderItemId,
    String productName,
    String productSku,
    Integer quantity,
    String unit,
    BigDecimal unitPrice,
    BigDecimal subtotal
) {}