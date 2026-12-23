package com.example.transactionmanagement.dto;

import com.example.transactionmanagement.entity.UserEntity;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(UUID id, String username, boolean admin, LocalDateTime createdAt) {

    public static UserResponse from(UserEntity user) {
        return new UserResponse(user.getId(), user.getUsername(), user.isAdmin(), user.getCreatedAt());
    }
}
