package com.daybasket.dto.inventory;

public record InventoryAdjustmentRequest(
    Long productId,
    String adjustmentType,
    Integer quantity,
    String reason
) {
}