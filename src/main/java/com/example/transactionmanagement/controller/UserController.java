package com.example.transactionmanagement.controller;

import com.example.transactionmanagement.dto.*;
import com.example.transactionmanagement.security.CurrentUser;
import com.example.transactionmanagement.service.UserServiceInterface;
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
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserServiceInterface userService;

    @GetMapping
    public PaginationResponse<UserResponse> getAllUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt", "id").descending());
        return userService.getAllUsers(pageable);
    }

    @GetMapping("/{id}")
    public UserResponse getOneUser(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable UUID id) {
        currentUser.requireAccessTo(id);
        return userService.getOneUser(id);
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        var user = userService.createUser(request);
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        currentUser.requireAccessTo(id);
        return userService.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable UUID id) {
        currentUser.requireAccessTo(id);
        userService.deleteUser(id);
    }

    @PatchMapping("/{id}/role")
    public UserResponse updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRoleRequest request
            )
    {
        return userService.updateRole(id, request);
    }
}
