package com.example.transactionmanagement.repository;

import com.example.transactionmanagement.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByTokenHashAndTokenExpiresAtAfter(String tokenHash, Instant now);

    boolean existsByUsername(String username);
}
