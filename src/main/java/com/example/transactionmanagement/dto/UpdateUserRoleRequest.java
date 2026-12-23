package com.example.transactionmanagement.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(

        @NotNull(message = "Field admin wajib diisi")
        Boolean admin

) {
}