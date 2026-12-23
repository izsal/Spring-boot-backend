package com.example.transactionmanagement.service.impl;

import com.example.transactionmanagement.dto.*;
import com.example.transactionmanagement.entity.UserEntity;
import com.example.transactionmanagement.exception.ConflictException;
import com.example.transactionmanagement.exception.ResourceNotFoundException;
import com.example.transactionmanagement.repository.TransactionRepository;
import com.example.transactionmanagement.repository.UserRepository;
import com.example.transactionmanagement.service.UserServiceInterface;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserServiceInterface {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PaginationResponse<UserResponse> getAllUsers(Pageable pageable) {
        return PaginationResponse.from(userRepository.findAll(pageable).map(UserResponse::from));
    }

    @Override
    public UserResponse getOneUser(UUID id) {
        return UserResponse.from(findById(id));
    }

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        checkUsernameAvailable(request.username());
        var user = new UserEntity(request.username(), passwordEncoder.encode(request.password()));
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        var user = findById(id);
        if (!user.getUsername().equals(request.username())) {
            checkUsernameAvailable(request.username());
            user.rename(request.username());
        }
        if (request.password() != null) {
            user.changePassword(passwordEncoder.encode(request.password()));
        }
        // JPA synchronizes changes to the managed entity at commit.
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public void deleteUser(UUID id) {

        var user = findForDemotionOrDeletion(id);

        if (transactionRepository.existsByUserId(id)) {
            throw new ConflictException(
                    "User masih memiliki transaksi"
            );
        }

        userRepository.delete(user);
    }

    private UserEntity findById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
    }

    private void checkUsernameAvailable(String username) {
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username sudah digunakan");
        }
    }

    @Override
    @Transactional
    public UserResponse updateRole(
            UUID id,
            UpdateUserRoleRequest request
    ) {
        boolean newAdmin = request.admin();

        var user = newAdmin
                ? findById(id)
                : findForDemotionOrDeletion(id);

        user.changeRole(newAdmin);

        return UserResponse.from(user);
    }

    private UserEntity findForDemotionOrDeletion(UUID id) {

        var admins = userRepository
                .findAllByAdminTrueOrderByIdAsc();

        var user = findById(id);

        if (user.isAdmin() && admins.size() <= 1) {
            throw new ConflictException(
                    "Harus ada minimal satu admin"
            );
        }

        return user;
    }
}
