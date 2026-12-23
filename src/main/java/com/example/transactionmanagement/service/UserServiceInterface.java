package com.example.transactionmanagement.service;

import com.example.transactionmanagement.dto.CreateUserRequest;
import com.example.transactionmanagement.dto.PaginationResponse;
import com.example.transactionmanagement.dto.UpdateUserRequest;
import com.example.transactionmanagement.dto.UserResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserServiceInterface {

    PaginationResponse<UserResponse> getAllUsers(Pageable pageable);

    UserResponse getOneUser(UUID id);

    UserResponse createUser(CreateUserRequest request);

    UserResponse updateUser(UUID id, UpdateUserRequest request);

    void deleteUser(UUID id);
}
