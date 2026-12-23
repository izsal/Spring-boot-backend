package com.example.transactionmanagement.dto;

import com.example.transactionmanagement.entity.TransactionEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        String reference,
        BigDecimal amount,
        String status,
        UUID userId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static TransactionResponse from(TransactionEntity transaction) {
        var user = transaction.getUser();
        return new TransactionResponse(
                transaction.getId(), transaction.getReference(), transaction.getAmount(),
                transaction.getStatus(), user == null ? null : user.getId(),
                transaction.getCreatedAt(), transaction.getUpdatedAt()
        );
    }
}
