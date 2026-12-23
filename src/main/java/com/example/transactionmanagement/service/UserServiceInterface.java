package com.example.transactionmanagement.service;

import com.example.transactionmanagement.dto.*;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserServiceInterface {

    PaginationResponse<UserResponse> getAllUsers(Pageable pageable);

    UserResponse getOneUser(UUID id);

    UserResponse createUser(CreateUserRequest request);

    UserResponse updateUser(UUID id, UpdateUserRequest request);

    UserResponse updateRole(
            UUID id,
            UpdateUserRoleRequest request
    );

    void deleteUser(UUID id);
}
