package com.sanele.bookings.dto;

public record AuthResponse(
        String token,
        String tokenType,
        String email,
        String role,
        long expiresInMinutes
) {}
