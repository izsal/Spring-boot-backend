package com.example.transactionmanagement.security;

import org.springframework.security.access.AccessDeniedException;

import java.util.UUID;

public record CurrentUser(UUID id, boolean admin) {

    public void requireAccessTo(UUID userId) {
        if (!admin && !id.equals(userId)) {
            throw new AccessDeniedException("Akses ditolak");
        }
    }
}
