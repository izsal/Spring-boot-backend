package com.example.transactionmanagement.controller;

import com.example.transactionmanagement.dto.CreateTransactionRequest;
import com.example.transactionmanagement.dto.PaginationResponse;
import com.example.transactionmanagement.dto.TransactionResponse;
import com.example.transactionmanagement.dto.UpdateTransactionRequest;
import com.example.transactionmanagement.entity.TransactionStatus;
import com.example.transactionmanagement.security.CurrentUser;
import com.example.transactionmanagement.service.TransactionServiceInterface;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionServiceInterface transactionService;

    @GetMapping
    public PaginationResponse<TransactionResponse> getAllTransactions(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) TransactionStatus status) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt", "id").descending());
        return transactionService.getAllTransactions(currentUser, userId, status, pageable);
    }

    @GetMapping("/{reference}")
    public TransactionResponse getOneTransaction(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable String reference) {
        return transactionService.getOneTransaction(currentUser, reference);
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody CreateTransactionRequest request) {
        var transaction = transactionService.createTransaction(currentUser, request);
        return ResponseEntity.created(URI.create("/api/transactions/" + transaction.reference())).body(transaction);
    }

    @PutMapping("/{id}")
    public TransactionResponse updateTransaction(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTransactionRequest request) {
        return transactionService.updateTransaction(currentUser, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTransaction(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable UUID id) {
        transactionService.deleteTransaction(currentUser, id);
    }
}
