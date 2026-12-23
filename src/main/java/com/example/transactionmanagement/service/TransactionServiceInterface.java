package com.example.transactionmanagement.service;

import com.example.transactionmanagement.dto.CreateTransactionRequest;
import com.example.transactionmanagement.dto.PaginationResponse;
import com.example.transactionmanagement.dto.TransactionResponse;
import com.example.transactionmanagement.dto.UpdateTransactionRequest;
import com.example.transactionmanagement.entity.TransactionStatus;
import com.example.transactionmanagement.security.CurrentUser;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TransactionServiceInterface {

    PaginationResponse<TransactionResponse> getAllTransactions(
            CurrentUser currentUser, UUID userId, TransactionStatus status, Pageable pageable);

    TransactionResponse getOneTransaction(CurrentUser currentUser, String reference);

    TransactionResponse createTransaction(CurrentUser currentUser, CreateTransactionRequest request);

    TransactionResponse updateTransaction(CurrentUser currentUser, UUID id, UpdateTransactionRequest request);

    void deleteTransaction(CurrentUser currentUser, UUID id);
}
