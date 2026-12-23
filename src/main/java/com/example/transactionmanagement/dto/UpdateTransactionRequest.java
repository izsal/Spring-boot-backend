package com.example.transactionmanagement.dto;

import com.example.transactionmanagement.entity.TransactionStatus;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record UpdateTransactionRequest(
        @NotNull @Positive @Digits(integer = 19, fraction = 2)
        BigDecimal amount,

        @NotNull TransactionStatus status
) {
}
