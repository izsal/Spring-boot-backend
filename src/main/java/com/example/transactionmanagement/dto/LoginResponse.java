package com.example.transactionmanagement.dto;

import java.time.Instant;

public record LoginResponse(String tokenType, String accessToken, Instant expiresAt, UserResponse user) {
}
