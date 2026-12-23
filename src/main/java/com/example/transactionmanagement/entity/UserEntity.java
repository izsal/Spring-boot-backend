package com.example.transactionmanagement.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @JsonIgnore
    @Column(name = "password", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private boolean admin;

    @Getter(AccessLevel.NONE)
    @Column(name = "token_hash", unique = true, length = 64)
    private String tokenHash;

    @Getter(AccessLevel.NONE)
    @Column(name = "token_expires_at")
    private Instant tokenExpiresAt;

    @Version
    @SuppressWarnings("unused") // Hibernate increments this field during optimistic locking.
    private long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @SuppressWarnings("unused") // Hibernate populates this field on insert.
    private LocalDateTime createdAt;

    public UserEntity(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public void rename(String username) {
        this.username = username;
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
        revokeToken();
    }

    public void issueToken(String hash, Instant expiresAt) {
        this.tokenHash = hash;
        this.tokenExpiresAt = expiresAt;
    }

    public void revokeToken() {
        this.tokenHash = null;
        this.tokenExpiresAt = null;
    }

    public void changeRole(boolean newAdmin) {
        if (this.admin == newAdmin) {
            return;
        }

        this.admin = newAdmin;
        revokeToken();
    }
}
