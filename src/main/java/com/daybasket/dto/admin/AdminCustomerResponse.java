package com.daybasket.dto.admin;

import java.time.LocalDateTime;

public record AdminCustomerResponse(
    Long customerId,
    Long userId,
    String fullName,
    String email,
    String phone,
    Boolean isActive,
    LocalDateTime registeredAt
) {
}