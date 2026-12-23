package com.example.transactionmanagement.service.impl;

import com.example.transactionmanagement.dto.CreateTransactionRequest;
import com.example.transactionmanagement.dto.PaginationResponse;
import com.example.transactionmanagement.dto.TransactionResponse;
import com.example.transactionmanagement.dto.UpdateTransactionRequest;
import com.example.transactionmanagement.entity.TransactionEntity;
import com.example.transactionmanagement.entity.TransactionStatus;
import com.example.transactionmanagement.entity.UserEntity;
import com.example.transactionmanagement.exception.ConflictException;
import com.example.transactionmanagement.exception.ResourceNotFoundException;
import com.example.transactionmanagement.repository.TransactionRepository;
import com.example.transactionmanagement.repository.UserRepository;
import com.example.transactionmanagement.security.CurrentUser;
import com.example.transactionmanagement.service.TransactionServiceInterface;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransactionServiceImpl implements TransactionServiceInterface {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Override
    public PaginationResponse<TransactionResponse> getAllTransactions(
            CurrentUser currentUser, UUID userId, TransactionStatus status, Pageable pageable) {
        if (userId != null) {
            currentUser.requireAccessTo(userId);
        } else if (!currentUser.admin()) {
            userId = currentUser.id();
        }
        String statusFilter = status == null ? null : status.name();
        var transactions = transactionRepository.search(userId, statusFilter, pageable);
        return PaginationResponse.from(transactions.map(TransactionResponse::from));
    }

    @Override
    public TransactionResponse getOneTransaction(CurrentUser currentUser, String reference) {
        return transactionRepository.findByReference(reference)
                .filter(transaction -> canAccess(currentUser, transaction))
                .map(TransactionResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));
    }

    @Override
    @Transactional
    public TransactionResponse createTransaction(CurrentUser currentUser, CreateTransactionRequest request) {
        UUID userId = request.userId() == null ? currentUser.id() : request.userId();
        currentUser.requireAccessTo(userId);
        if (transactionRepository.existsByReference(request.reference())) {
            throw new ConflictException("Reference sudah digunakan");
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        var status = request.status() == null ? TransactionStatus.PENDING : request.status();
        var transaction = new TransactionEntity(request.reference(), request.amount(), status, user);
        return TransactionResponse.from(transactionRepository.saveAndFlush(transaction));
    }

    @Override
    @Transactional
    public TransactionResponse updateTransaction(CurrentUser currentUser, UUID id, UpdateTransactionRequest request) {
        var transaction = findById(currentUser, id);
        transaction.update(request.amount(), request.status());
        // Flush now so the response includes the new @UpdateTimestamp.
        transactionRepository.flush();
        return TransactionResponse.from(transaction);
    }

    @Override
    @Transactional
    public void deleteTransaction(CurrentUser currentUser, UUID id) {
        transactionRepository.delete(findById(currentUser, id));
    }

    private boolean canAccess(CurrentUser currentUser, TransactionEntity transaction) {
        return currentUser.admin() || (transaction.getUser() != null
                && currentUser.id().equals(transaction.getUser().getId()));
    }

    private TransactionEntity findById(CurrentUser currentUser, UUID id) {
        return transactionRepository.findById(id)
                .filter(transaction -> canAccess(currentUser, transaction))
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));
    }
}
