package com.example.transactionmanagement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transactions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(updatable = false, nullable = false, unique = true, length = 50)
    private String reference;

    @Column(nullable = false, precision = 21, scale = 2)
    private BigDecimal amount;

    // V1 accepted arbitrary status strings. Keep old rows readable.
    @Column(nullable = false, length = 10)
    private String status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private UserEntity user;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public TransactionEntity(String reference, BigDecimal amount, TransactionStatus status, UserEntity user) {
        this.reference = reference;
        this.user = user;
        update(amount, status);
    }

    public void update(BigDecimal amount, TransactionStatus status) {
        this.amount = amount;
        this.status = status.name();
    }
}
