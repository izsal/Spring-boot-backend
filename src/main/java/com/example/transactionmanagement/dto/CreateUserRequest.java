package com.example.transactionmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_.-]{3,50}", message = "Gunakan 3–50 huruf, angka, _, . atau -")
        String username,

        @NotBlank @Size(min = 8, max = 128)
        String password
) {
}
