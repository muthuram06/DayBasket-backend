package com.daybasket.dto.admin;

public record UpdateDeliveryPartnerRequest(
    String fullName,
    String email,
    String phone
) {}