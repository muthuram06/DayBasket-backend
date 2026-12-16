package com.daybasket.dto.admin;

public record AdminCustomerAddressResponse(
    Long addressId,
    String addressLine,
    String city,
    String state,
    String pincode,
    String landmark,
    Boolean isDefault
) {
}