package com.daybasket.dto.auth;

public record AuthResponse(
    String token,
    String tokenType,
    Long userId,
    String fullName,
    String email,
    String phone,
    String role
) {}