package com.example.transactionmanagement.repository;

import com.example.transactionmanagement.entity.TransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionEntity, UUID> {

    Optional<TransactionEntity> findByReference(String reference);

    boolean existsByReference(String reference);

    boolean existsByUserId(UUID userId);

    @Query("""
            select t from TransactionEntity t
            where (:userId is null or t.user.id = :userId)
              and (:status is null or t.status = :status)
            """)
    Page<TransactionEntity> search(UUID userId, String status, Pageable pageable);
}
