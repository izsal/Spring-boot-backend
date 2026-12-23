package com.example.transactionmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_.-]{3,50}", message = "Gunakan 3–50 huruf, angka, _, . atau -")
        String username,

        @Size(min = 8, max = 128)
        @Pattern(regexp = "(?s).*\\S.*", message = "Password tidak boleh hanya berisi spasi")
        String password
) {
}
