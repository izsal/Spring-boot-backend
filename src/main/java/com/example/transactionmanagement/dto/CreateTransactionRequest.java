package com.example.transactionmanagement.dto;

import com.example.transactionmanagement.entity.TransactionStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateTransactionRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,50}", message = "Gunakan 1–50 huruf, angka, _ atau -")
        String reference,

        @NotNull @Positive @Digits(integer = 19, fraction = 2)
        BigDecimal amount,

        TransactionStatus status,
        UUID userId
) {
}
