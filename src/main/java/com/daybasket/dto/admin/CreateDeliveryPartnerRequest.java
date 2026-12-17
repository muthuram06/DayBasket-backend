package com.daybasket.dto.admin;

public record CreateDeliveryPartnerRequest(
    String fullName,
    String email,
    String phone,
    String password
) {}