package com.daybasket.dto.admin;

import java.time.LocalDateTime;
import java.util.List;

public record AdminCustomerDetailResponse(
    Long customerId,
    Long userId,
    String fullName,
    String email,
    String phone,
    Boolean isActive,
    LocalDateTime registeredAt,
    List<AdminCustomerAddressResponse> addresses,
    List<AdminCustomerOrderResponse> orders
) {}